#include "files.h"

#include <algorithm>
#include <cerrno>
#include <climits>
#include <cstdio>
#include <cstring>
#include <dirent.h>
#include <fcntl.h>
#include <strings.h>
#include <sys/stat.h>
#include <unistd.h>

struct retro_vfs_file_handle {
    std::string path;
    int descriptor;
    int64_t position = 0;
    bool ours; // One of the files below, which stays open.
};

struct retro_vfs_dir_handle {
    std::string path;
    DIR* directory;
    dirent* entry = nullptr;
};

namespace {

const std::string FOLDER = "/joyride/";
std::vector<Files::File> files;

int find(const char* path) {
    if (strncmp(path, FOLDER.c_str(), FOLDER.size()) != 0) return -1;
    const char* name = path + FOLDER.size();
    for (const auto& file : files) {
        if (strcasecmp(file.name.c_str(), name) == 0) return file.descriptor; // Sheets made on Windows mix up capitals.
    }
    return -1;
}

const char* getPath(retro_vfs_file_handle* file) { return file->path.c_str(); }

retro_vfs_file_handle* open(const char* path, unsigned mode, unsigned) {
    bool writes = mode & RETRO_VFS_FILE_ACCESS_WRITE;
    int ours = find(path);
    if (ours >= 0) return writes ? nullptr : new retro_vfs_file_handle{path, ours, 0, true};
    int flags = !writes ? O_RDONLY : (mode & RETRO_VFS_FILE_ACCESS_READ ? O_RDWR : O_WRONLY) | O_CREAT |
        (mode & RETRO_VFS_FILE_ACCESS_UPDATE_EXISTING ? 0 : O_TRUNC);
    int opened = ::open(path, flags | O_CLOEXEC, 0600);
    return opened < 0 ? nullptr : new retro_vfs_file_handle{path, opened, 0, false};
}

int close(retro_vfs_file_handle* file) {
    int result = file->ours ? 0 : ::close(file->descriptor);
    delete file;
    return result;
}

int64_t size(retro_vfs_file_handle* file) {
    struct stat64 info{};
    return fstat64(file->descriptor, &info) == 0 ? int64_t(info.st_size) : -1;
}

int64_t tell(retro_vfs_file_handle* file) { return file->position; }

int64_t seek(retro_vfs_file_handle* file, int64_t offset, int from) {
    int64_t base = from == RETRO_VFS_SEEK_POSITION_START ? 0 : from == RETRO_VFS_SEEK_POSITION_CURRENT ? file->position : size(file);
    if (base < 0 || base + offset < 0) return -1;
    return file->position = base + offset;
}

// At a position of our own, because several readers can share one of our files.
int64_t read(retro_vfs_file_handle* file, void* to, uint64_t length) {
    uint64_t done = 0;
    while (done < length) {
        ssize_t got = pread64(file->descriptor, static_cast<char*>(to) + done, length - done, file->position);
        if (got < 0) return done ? int64_t(done) : -1;
        if (got == 0) break;
        done += uint64_t(got);
        file->position += got;
    }
    return int64_t(done);
}

int64_t write(retro_vfs_file_handle* file, const void* from, uint64_t length) {
    ssize_t done = pwrite64(file->descriptor, from, length, file->position);
    if (done > 0) file->position += done;
    return done;
}

int flush(retro_vfs_file_handle*) { return 0; }
int removeFile(const char* path) { return find(path) >= 0 ? -1 : ::remove(path); }
int renameFile(const char* from, const char* to) { return find(from) >= 0 || find(to) >= 0 ? -1 : ::rename(from, to); }
int64_t truncate(retro_vfs_file_handle* file, int64_t length) { return file->ours ? -1 : ftruncate64(file->descriptor, length); }

int statFile(const char* path, int32_t* length) {
    struct stat64 info{};
    int ours = find(path);
    if ((ours >= 0 ? fstat64(ours, &info) : stat64(path, &info)) != 0) return 0;
    if (length) *length = int32_t(std::min<int64_t>(info.st_size, INT32_MAX));
    return RETRO_VFS_STAT_IS_VALID | (S_ISDIR(info.st_mode) ? RETRO_VFS_STAT_IS_DIRECTORY : 0);
}

int makeFolder(const char* path) { return ::mkdir(path, 0700) == 0 ? 0 : errno == EEXIST ? -2 : -1; }

retro_vfs_dir_handle* openFolder(const char* path, bool) {
    DIR* directory = ::opendir(path);
    return directory ? new retro_vfs_dir_handle{path, directory} : nullptr;
}

bool readFolder(retro_vfs_dir_handle* folder) { return (folder->entry = ::readdir(folder->directory)) != nullptr; }
const char* entryName(retro_vfs_dir_handle* folder) { return folder->entry ? folder->entry->d_name : nullptr; }

bool entryIsFolder(retro_vfs_dir_handle* folder) {
    struct stat64 info{};
    return folder->entry && stat64((folder->path + "/" + folder->entry->d_name).c_str(), &info) == 0 && S_ISDIR(info.st_mode);
}

int closeFolder(retro_vfs_dir_handle* folder) {
    int result = ::closedir(folder->directory);
    delete folder;
    return result;
}

retro_vfs_interface functions{getPath, open, close, size, tell, seek, read, write, flush, removeFile, renameFile, truncate, statFile, makeFolder,
                              openFolder, readFolder, entryName, entryIsFolder, closeFolder};

} // namespace

void Files::set(std::vector<File> next) {
    for (const auto& file : files) ::close(file.descriptor);
    files = std::move(next);
}

bool Files::any() { return !files.empty(); }
std::string Files::path(const std::string& name) { return FOLDER + name; }
retro_vfs_interface* Files::interface() { return &functions; }
