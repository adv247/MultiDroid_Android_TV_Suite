package com.multidroid.core

/**
 * Tim cac goi da cai tren nhieu nguoi dung Android (Dual Messenger, Secure Folder,
 * work profile) va go bot ban sao. Chi xet goi do nguoi dung cai de tranh liet ke
 * hang tram app he thong dung chung giua cac profile.
 */
data class ProfileUser(val id: Int, val name: String)

data class ProfileClone(val packageName: String, val userIds: List<Int>)

object ProfileCloneEngine {

    suspend fun listUsers(): Result<List<ProfileUser>> = runCatching {
        val output = ShellActionRunner.execute("pm list users").getOrThrow()
        val users = Regex("UserInfo\\{(\\d+):([^:]*):").findAll(output).map { match ->
            val id = match.groupValues[1].toInt()
            val name = match.groupValues[2].trim().ifBlank { "user $id" }
            ProfileUser(id, name)
        }.toList()
        if (users.isEmpty()) {
            throw IllegalStateException("Không đọc được danh sách người dùng: $output")
        }
        users
    }

    suspend fun findClones(): Result<List<ProfileClone>> = runCatching {
        val users = listUsers().getOrThrow()
        val perUser = linkedMapOf<Int, Set<String>>()
        users.forEach { user ->
            val output = ShellActionRunner.execute("pm list packages -3 --user ${user.id}")
                .getOrElse { "" }
            perUser[user.id] = output.lineSequence()
                .map { it.trim().removePrefix("package:") }
                .filter { it.isNotBlank() && !it.startsWith("Error") && !it.startsWith("Exception") }
                .toSet()
        }
        val everyPackage = perUser.values.flatten().toSet()
        everyPackage.mapNotNull { packageName ->
            val owners = perUser.filterValues { packageName in it }.keys.sorted()
            if (owners.size > 1) ProfileClone(packageName, owners) else null
        }.sortedBy { it.packageName }
    }

    suspend fun removeFromUser(packageName: String, userId: Int): Result<String> =
        ShellActionRunner.execute("pm uninstall --user $userId $packageName")
            .map { it.ifBlank { "Đã gửi lệnh gỡ" } }
}
