package br.com.agendapro.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.agendapro.ui.theme.BentoBackgroundOled
import br.com.agendapro.ui.theme.BentoBorderSubtle
import br.com.agendapro.ui.theme.BentoSurfaceCard
import br.com.agendapro.ui.theme.BentoSurfacePressed
import br.com.agendapro.ui.theme.BentoTextSecondary
import br.com.agendapro.ui.theme.BentoWhite
import kotlinx.coroutines.launch

private data class OnboardingPagina(
    val titulo: String,
    val subtitulo: String,
    val icone: ImageVector,
    val destaques: List<Pair<ImageVector, String>>
)

@Composable
fun OnboardingScreen(
    aoConcluir: () -> Unit
) {
    val paginas = listOf(
        OnboardingPagina(
            titulo = "Bem-vindo ao AgendaPro",
            subtitulo = "Organização profissional, controle financeiro e agilidade em uma interface minimalista.",
            icone = Icons.Rounded.CalendarMonth,
            destaques = listOf(
                Icons.Rounded.Shield to "Zero processos ocultos: o app opera exclusivamente quando você o abre, preservando bateria e memória.",
                Icons.Rounded.CalendarMonth to "Visualização limpa em estilo Bento focada no que importa para o seu dia."
            )
        ),
        OnboardingPagina(
            titulo = "Como Funciona",
            subtitulo = "Registre atendimentos em segundos e acompanhe seus ganhos automaticamente.",
            icone = Icons.Rounded.AutoAwesome,
            destaques = listOf(
                Icons.Rounded.AutoAwesome to "Lançamento Inteligente: adicione serviços manualmente ou ditando por comando de voz.",
                Icons.Rounded.Payments to "Faturamento Automático: acompanhe sua receita semanal e mensal em tempo real sem planilhas."
            )
        ),
        OnboardingPagina(
            titulo = "Sobre o Projeto",
            subtitulo = "Desenvolvido por Samuel Marques",
            icone = Icons.Rounded.Code,
            destaques = listOf(
                Icons.Rounded.Code to "Arquitetura nativa em Kotlin e Jetpack Compose projetada para máxima fluidez e baixo consumo.",
                Icons.Rounded.Shield to "Privacidade e ciclo limpo: registros antigos são higienizados automaticamente após 90 dias."
            )
        )
    )

    val pagerState = rememberPagerState(pageCount = { paginas.size })
    val coroutineScope = rememberCoroutineScope()

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = BentoBackgroundOled
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Barra superior com botão Pular
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                if (pagerState.currentPage < paginas.lastIndex) {
                    TextButton(onClick = aoConcluir) {
                        Text(
                            text = "Pular",
                            color = BentoTextSecondary,
                            fontSize = 14.sp
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.height(48.dp))
                }
            }

            // Carrossel de páginas
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { indice ->
                val pagina = paginas[indice]
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    // Ícone principal em destaque
                    Surface(
                        modifier = Modifier.size(80.dp),
                        shape = RoundedCornerShape(24.dp),
                        color = BentoSurfaceCard,
                        border = BorderStroke(1.dp, BentoBorderSubtle)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = pagina.icone,
                                contentDescription = null,
                                tint = BentoWhite,
                                modifier = Modifier.size(38.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(28.dp))

                    Text(
                        text = pagina.titulo,
                        color = BentoWhite,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = pagina.subtitulo,
                        color = BentoTextSecondary,
                        fontSize = 15.sp,
                        textAlign = TextAlign.Center,
                        lineHeight = 21.sp
                    )

                    Spacer(modifier = Modifier.height(32.dp))

                    // Cartões Bento com os detalhes da etapa
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        pagina.destaques.forEach { (iconeItem, textoItem) ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = BentoSurfaceCard,
                                border = BorderStroke(1.dp, BentoBorderSubtle),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = iconeItem,
                                        contentDescription = null,
                                        tint = BentoWhite,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.width(14.dp))
                                    Text(
                                        text = textoItem,
                                        color = BentoWhite,
                                        fontSize = 13.5.sp,
                                        lineHeight = 19.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Indicadores de página (bolinhas)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(vertical = 20.dp)
            ) {
                repeat(paginas.size) { indice ->
                    val selecionado = pagerState.currentPage == indice
                    Box(
                        modifier = Modifier
                            .height(8.dp)
                            .width(if (selecionado) 24.dp else 8.dp)
                            .clip(CircleShape)
                            .background(if (selecionado) BentoWhite else BentoSurfacePressed)
                    )
                }
            }

            // Botão de ação inferior
            Button(
                onClick = {
                    if (pagerState.currentPage < paginas.lastIndex) {
                        coroutineScope.launch {
                            pagerState.animateScrollToPage(pagerState.currentPage + 1)
                        }
                    } else {
                        aoConcluir()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = BentoWhite,
                    contentColor = BentoBackgroundOled
                )
            ) {
                Text(
                    text = if (pagerState.currentPage < paginas.lastIndex) "Continuar" else "Começar a Usar",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
