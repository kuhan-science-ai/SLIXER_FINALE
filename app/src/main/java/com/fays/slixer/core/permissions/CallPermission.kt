package com.fays.slixer.core.permissions

interface CallPermission {
    suspend fun requestMicrophone(): Boolean
    suspend fun requestCamera(): Boolean
}
