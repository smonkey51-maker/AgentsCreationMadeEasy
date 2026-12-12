package app.agenti

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.action.actionStartActivity
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Column
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle

/** Widget della home: elenco degli agenti del contesto attivo. Un tocco invia l'agente a Claude. */
class AgentsWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val store = Store(context)
        val ctx = store.activeContext()
        val agents = store.agents(ctx.slug)
        provideContent { GlanceTheme { WidgetContent(ctx, agents) } }
    }
}

class AgentsWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = AgentsWidget()
}

@Composable
private fun WidgetContent(ctx: Ctx, agents: List<Agent>) {
    Column(GlanceModifier.fillMaxSize().background(GlanceTheme.colors.widgetBackground).padding(12.dp)) {
        Text(
            ctx.name,
            modifier = GlanceModifier.fillMaxWidth().padding(bottom = 6.dp).clickable(actionStartActivity<MainActivity>()),
            style = TextStyle(fontWeight = FontWeight.Bold, fontSize = 16.sp, color = GlanceTheme.colors.onSurface),
        )
        if (agents.isEmpty()) {
            Text("Nessun agente", style = TextStyle(fontSize = 15.sp, color = GlanceTheme.colors.onSurfaceVariant))
        } else {
            LazyColumn {
                items(agents, itemId = { it.id.hashCode().toLong() }) { agent ->
                    Text(
                        agent.name,
                        modifier = GlanceModifier.fillMaxWidth().padding(vertical = 11.dp).clickable(
                            actionStartActivity<ShareActivity>(
                                actionParametersOf(ActionParameters.Key<String>(ShareActivity.AGENT_ID) to agent.id)
                            )
                        ),
                        style = TextStyle(fontSize = 15.sp, color = GlanceTheme.colors.onSurface),
                    )
                }
            }
        }
    }
}
