package org.jetbrains.youtrapdemo.components

import androidx.compose.runtime.Composable
import com.varabyte.kobweb.silk.components.text.SpanText
import org.jetbrains.compose.web.css.*
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.Img

@Composable
fun HeaderBar(userName: String?, avatarUrl: String?) {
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
        Div({ style { display(DisplayStyle.Flex); gap(0.5.cssRem); alignItems(AlignItems.Center) } }) {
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
        }
    }
}