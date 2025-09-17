package org.jetbrains.youtrapdemo.pages

import androidx.compose.runtime.Composable
import com.varabyte.kobweb.core.Page
import com.varabyte.kobweb.core.rememberPageContext
import com.varabyte.kobweb.silk.components.forms.Button
import com.varabyte.kobweb.silk.components.text.SpanText
import org.jetbrains.compose.web.css.*
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.Img

@Page("/login")
@Composable
fun LoginPage() {
    val ctx = rememberPageContext()
    Div({ style {
        width(100.vw); height(100.vh);
        display(DisplayStyle.Flex);
        justifyContent(JustifyContent.Center);
        alignItems(AlignItems.Center);
        backgroundColor(Color("#FAFBFD"))
    } }) {
        Div({ style {
            padding(2.cssRem);
            borderRadius(12.px);
            backgroundColor(Color.white)
            property("box-shadow", "0 10px 30px rgba(0,0,0,.08)")
            property("border", "1px solid #E4E7EB")
            minWidth(360.px)
            textAlign("center")
            color(Color("#2F3A4A"))
        } }) {
            Img(src = "/youtrap-logo.svg", alt = "YouTrap Logo") {
                style { width(140.px); height(34.px); property("object-fit", "contain"); marginBottom(0.5.cssRem) }
            }
            Div({ style { fontWeight(600); fontSize(1.25.cssRem); marginTop(0.25.cssRem) } }) { SpanText("Welcome to YouTrap") }
            Div({ style { color(Color.gray); fontSize(0.95.cssRem); marginTop(0.25.cssRem) } }) { SpanText("Sign in to continue") }
            Div({ style { marginTop(1.25.cssRem) } }) {
                Button(onClick = {
                    ctx.router.navigateTo("https://youtrapbackend.onrender.com/oauth2/authorization/google")
//                    ctx.router.navigateTo("https://73b75f9736dd.ngrok-free.app/oauth2/authorization/google")
                }) {
                    SpanText("Sign in with Google")
                }
            }
        }
    }
}
