// Lets an engine read files that are already open. Android hands those out one by one, and never says where they are.
#pragma once

#include <string>
#include <vector>

#include "libretro.h"

class Files {
public:
    struct File {
        std::string name;
        int descriptor;
    };

    /** Takes them over, and closes them when others take their place. */
    static void set(std::vector<File> files);
    static bool any();

    /** What an engine has to call a file to get it. */
    static std::string path(const std::string& name);

    /** For engines that ask for it. Everything else they open is an ordinary file. */
    static retro_vfs_interface* interface();
};
