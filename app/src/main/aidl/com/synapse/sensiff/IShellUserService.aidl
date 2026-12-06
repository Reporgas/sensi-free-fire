package com.synapse.sensiff;

interface IShellUserService {
    String runCommand(String command) = 1;
    void destroy() = 16777114;
}
