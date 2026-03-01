package org.ichoose.app.core.auth

interface SessionManager {
    fun readToken(): String?
    fun clear()
}
