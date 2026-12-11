package com.kira.shell.shizuku;

interface IShizukuShellService {
    void destroy() = 16777114; // Reserved destroy method defined by Shizuku server.

    /** Returns JSON: {"stdout":"...","stderr":"...","exitCode":0}. */
    String exec(String command) = 1;

    /** Writes one binary chunk; append=false truncates/creates remotePath. */
    void writeFileChunk(String remotePath, in byte[] chunk, boolean append) = 2;
}
