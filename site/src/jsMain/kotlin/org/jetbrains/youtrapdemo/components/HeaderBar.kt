package org.jetbrains.youtrapdemo.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.varabyte.kobweb.silk.components.text.SpanText
import org.jetbrains.compose.web.css.*
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.Img

@Composable
fun HeaderBar(userName: String?, avatarUrl: String?) {
    Div({ style { display(DisplayStyle.Flex); justifyContent(JustifyContent.SpaceBetween); alignItems(AlignItems.Center); padding(0.75.cssRem) } }) {
        SpanText("YouTrap")
        Div({ style { display(DisplayStyle.Flex); gap(0.5.cssRem) } }) {
            if (!avatarUrl.isNullOrBlank()) {
                Img(src = avatarUrl, alt = "avatar") { style { width(24.px); height(24.px); borderRadius(50.percent) } }
            }
            SpanText(userName ?: "Guest")
        }
    }
}