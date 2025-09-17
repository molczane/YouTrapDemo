package org.jetbrains.youtrapdemo.pages

import androidx.compose.runtime.Composable
import com.varabyte.kobweb.core.Page
import com.varabyte.kobweb.core.rememberPageContext
import com.varabyte.kobweb.silk.components.forms.Button
import com.varabyte.kobweb.silk.components.text.SpanText
import kotlinx.browser.window
import org.jetbrains.compose.web.css.*
import org.jetbrains.compose.web.dom.Div

@Page("/login")
@Composable
fun LoginPage() {
    val ctx = rememberPageContext()
    Div({ style { width(100.vw); height(100.vh); display(DisplayStyle.Flex); justifyContent(JustifyContent.Center); alignItems(AlignItems.Center) } }) {
        Div({ style { padding(2.cssRem); borderRadius(8.px); border { style(LineStyle.Solid); width(1.px); color(Color.lightgray) } } }) {
            SpanText("YouTrap")
            Div({ style { marginTop(1.cssRem) } }) {
                Button(onClick = {
                    // Try backend login, else mock login by navigating to main
                    ctx.router.navigateTo("https://youtrapbackend.onrender.com/oauth2/authorization/google")
//                    window.fetch("api/auth/login").then({ _ ->
//                        ctx.router.navigateTo("/")
//                    }, { _ -> ctx.router.navigateTo("/login") })
                }) {
                    SpanText("Sign in with Google (Mock)")
                }
            }
        }
    }
}
