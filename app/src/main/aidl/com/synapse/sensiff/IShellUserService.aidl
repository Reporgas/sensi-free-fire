package com.synapse.sensiff;

interface IShellUserService {
    String runCommand(String command);
    void destroy() = 16777114;
}
