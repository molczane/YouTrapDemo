package org.jetbrains.youtrapdemo.components

import androidx.compose.runtime.*
import com.varabyte.kobweb.compose.ui.Modifier
import com.varabyte.kobweb.compose.ui.modifiers.color
import com.varabyte.kobweb.silk.components.text.SpanText
import org.jetbrains.compose.web.css.*
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.Img
import org.jetbrains.compose.web.dom.Button

@Composable
fun HeaderBar(userName: String?, avatarUrl: String?, onLogout: (() -> Unit)? = null) {
    var menuOpen by remember { mutableStateOf(false) }

    // YouTrack-like top bar: dark background, subtle shadow, left logo + title, right user area
    Div({
        style {
            display(DisplayStyle.Flex)
            justifyContent(JustifyContent.SpaceBetween)
            alignItems(AlignItems.Center)
            padding(0.75.cssRem)
            backgroundColor(rgb(31, 35, 48)) // dark header
            color(Color.white)
            property("box-shadow", "0 2px 8px rgba(0,0,0,.25)")
            position(Position.Sticky)
            top(0.px)
            property("z-index", "10")
        }
        onClick {
            // Clicking header background closes the menu if open
            if (menuOpen) menuOpen = false
        }
    }) {
        // Left: Logo + Title
        Div({ style { display(DisplayStyle.Flex); alignItems(AlignItems.Center); gap(0.5.cssRem) } }) {
            Img(src = "/youtrap-logo.svg", alt = "YouTrap Logo") {
                style {
                    width(112.px)
                    height(28.px)
                    property("object-fit", "contain")
                    opacity(0.95)
                }
            }
            // Optional small divider/accent
            Div({ style { width(1.px); height(22.px); backgroundColor(Color("rgba(255,255,255,0.15)")) } }) {}
            SpanText("YouTrap")
        }

        // Right: user avatar + name
        Div({
            style {
                display(DisplayStyle.Flex)
                gap(0.5.cssRem)
                alignItems(AlignItems.Center)
                position(Position.Relative)
                property("cursor", "pointer")
            }
            attr("role", "button")
            attr("tabindex", "0")
            attr("aria-expanded", if (menuOpen) "true" else "false")
            onClick { evt ->
                evt.stopPropagation()
                menuOpen = !menuOpen
            }
            onKeyDown { evt ->
                val key = evt.key
                if (key == "Enter" || key == " ") {
                    evt.preventDefault()
                    menuOpen = !menuOpen
                }
            }
        }) {
            if (!avatarUrl.isNullOrBlank()) {
                Img(src = avatarUrl, alt = "avatar") {
                    style {
                        width(28.px)
                        height(28.px)
                        borderRadius(50.percent)
                        property("box-shadow", "0 0 0 2px rgba(255,255,255,.15)")
                    }
                }
            }
            Div({ style { fontSize(0.95.cssRem); color(Color("rgba(255,255,255,0.9)")) } }) { SpanText(userName ?: "Guest") }

            if (menuOpen) {
                Div({ style {
                    position(Position.Absolute)
                    top(36.px)
                    right(0.px)
                    backgroundColor(Color.white)
                    color(Color("#2F3A4A"))
                    borderRadius(8.px)
                    property("box-shadow", "0 8px 24px rgba(0,0,0,.18)")
                    property("border", "1px solid #E4E7EB")
                    padding(0.5.cssRem)
                    minWidth(160.px)
                }
                onClick { evt -> evt.stopPropagation() }
                }) {
                    Div({ style { padding(0.5.cssRem); fontSize(0.9.cssRem) } }) { SpanText(userName ?: "Signed in") }
                    Div({ style { property("border-top", "1px solid #EDEFF2"); marginTop(0.25.cssRem) } }) {}
                    Button(attrs = {
                        onClick {
                            menuOpen = false
                            onLogout?.invoke()
                        }
                        style {
                            width(100.percent)
                            textAlign("left")
                            padding(0.5.cssRem)
                            borderRadius(6.px)
                            property("border", "1px solid transparent")
                            backgroundColor(Color.transparent)
                            property("cursor", "pointer")
                            property("transition", "background-color .15s ease, border-color .15s ease")
                        }
                    }) { SpanText("Sign out", Modifier.color(Color.black)) }
                }
            }
        }
    }
}