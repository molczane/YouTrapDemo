package org.jetbrains.youtrap.api

import com.varabyte.kobweb.api.Api
import com.varabyte.kobweb.api.ApiContext
import com.varabyte.kobweb.api.http.setBodyText
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

private const val SESSION_COOKIE = "YOU_TRAP_SESSION"
private val sessions = mutableMapOf<String, UserProfile>()

@Api(routeOverride = "/auth/login")
fun login(ctx: ApiContext) {
    // Mock login: generate a fake user and set cookie. In real impl, redirect to Google OIDC.
    val id = UUID.randomUUID().toString()
    val user = UserProfile(id, name = "Mock User", email = "mock@example.com", avatarUrl = "https://www.gravatar.com/avatar?d=identicon")
    val token = UUID.randomUUID().toString()
    sessions[token] = user
    ctx.res.headers["Set-Cookie"] = "$SESSION_COOKIE=$token; Path=/; HttpOnly"
    ctx.res.setBodyText(Json.encodeToString(user))
}

@Api(routeOverride = "/auth/logout")
fun logout(ctx: ApiContext) {
    val token = ctx.req.headers["Cookie"]?.firstOrNull { it.startsWith("$SESSION_COOKIE=") }?.substringBefore(";")
    if (token != null) sessions.remove(token)
    ctx.res.headers["Set-Cookie"] = "$SESSION_COOKIE=; Path=/; Max-Age=0"
    ctx.res.setBodyText("OK")
}

@Api(routeOverride = "/auth/me")
fun me(ctx: ApiContext) {
    val user = currentUser(ctx)
    println("User: $user")
    if (user == null) {
        ctx.res.status = 401
        ctx.res.setBodyText("Unauthorized")
    } else {
        ctx.res.status = 200
        ctx.res.setBodyText(Json.encodeToString(user))
    }
}

internal fun currentUser(ctx: ApiContext): UserProfile? {
    val cookie = ctx.req.headers["Cookie"] ?: return null
    val token = cookie/*.split(";")*/
        .map { it.trim() }
        .firstOrNull { it.startsWith("$SESSION_COOKIE=") }
        ?.substringAfter("=")
        ?: return null
    return sessions[token]
}
