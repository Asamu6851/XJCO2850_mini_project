package com.swjtu.clubserver

import com.swjtu.clubserver.util.ensureSeedFiles
import java.io.File
import java.nio.file.Files

object TestData {

    /** Every test gets its own copy of the seed files, so tests do not affect each other. */
    fun newDir(): File {
        val dir = Files.createTempDirectory("club-server-test").toFile()
        ensureSeedFiles(dir)
        return dir
    }
}
