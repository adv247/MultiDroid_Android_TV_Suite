package com.multidroid.core

import android.os.Process

/**
 * Xac dinh nguoi dung Android hien tai.
 *
 * Lenh pm mac dinh tung bi hard-code --user 0. Tren may co nhieu nguoi dung
 * (ho so phu, work profile, Secure Folder cua Samsung) dieu do lam thao tac
 * nham sang user chinh hoac cai them mot ban sao vao ho so khac. Luon lay user
 * dang chay app de chi tac dong dung nguoi dung.
 */
object UserScope {

    private const val PER_USER_RANGE = 100000

    fun currentUserId(): Int = Process.myUid() / PER_USER_RANGE

    fun label(): String = when (val id = currentUserId()) {
        0 -> "người dùng chính (0)"
        else -> "người dùng $id"
    }

    /** Co nhieu hon mot nguoi dung tren may hay khong. */
    fun hasSecondaryProfile(): Boolean = currentUserId() != 0
}
