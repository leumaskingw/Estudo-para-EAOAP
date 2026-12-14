package com.example.domain

import com.example.data.model.EXAM_ID_2026
import com.example.data.model.EXAM_ID_2027
import com.example.data.model.ExamMetadata
import com.example.data.model.Question

data class EssayMotivatingParagraph(
    val heading: String? = null,
    val body: String,
    val isItalic: Boolean = false
)

data class EssayMotivatingText(
    val label: String,
    val title: String,
    val subtitleOrLead: String,
    val paragraphs: List<EssayMotivatingParagraph>
)

data class EssayProposalSpec(
    val examId: String,
    val year: Int,
    val displayTitle: String,
    val badgeLabel: String,
    val officialTheme: String,
    val genre: String,
    val maxLines: Int,
    val formatRequirements: String,
    val cardTitle: String,
    val cardSubtitle: String,
    val motivatingTexts: List<EssayMotivatingText>,
    val attentionBullets: List<String>,
    val editorPlaceholder: String,
    val mentorTip: String
)

data class LoadedExam(
    val metadata: ExamMetadata,
    val questions: List<Question>,
    val essayProposal: EssayProposalSpec?
)

object ExamCatalog {

    /**
     * Plug-and-play exam registry.
     * To add future EAOAP exams (e.g. 2024, 2025), drop the schemaVersion "1.0" JSON file into
     * `app/src/main/assets/` and add its filename to this EXAMS list.
     */
    val EXAMS: List<String> = listOf(
        "eaoap2027_ans_questions.json",
        "eaoap2026_ans_questions.json"
    )

    fun resolveEssayProposal(metadata: ExamMetadata): EssayProposalSpec? {
        return when (metadata.examId) {
            EXAM_ID_2027 -> proposal2027
            EXAM_ID_2026 -> proposal2026
            else -> metadata.essayPromptJson?.let { jsonPrompt ->
                EssayProposalSpec(
                    examId = metadata.examId,
                    year = metadata.year,
                    displayTitle = metadata.displayTitle,
                    badgeLabel = "PROPOSTA OFICIAL · ${metadata.displayTitle.uppercase()}",
                    officialTheme = jsonPrompt.theme,
                    genre = jsonPrompt.genre,
                    maxLines = jsonPrompt.maxLines,
                    formatRequirements = "Gênero: ${jsonPrompt.genre} · Norma-padrão · Máximo ${jsonPrompt.maxLines} linhas (meta 15–${jsonPrompt.maxLines}).",
                    cardTitle = "Proposta Oficial — ${metadata.displayTitle}",
                    cardSubtitle = "${jsonPrompt.genre} · Limite de ${jsonPrompt.maxLines} linhas",
                    motivatingTexts = emptyList(),
                    attentionBullets = listOf(
                        "Assuma um posicionamento claro sobre o tema sem tangenciar o recorte;",
                        "Privilegie coesão, coerência e modalidade formal da Língua Portuguesa;",
                        "Respeite o limite máximo de ${jsonPrompt.maxLines} linhas."
                    ),
                    editorPlaceholder = "Estruture em 4 parágrafos: Introdução com tese explícita + D1 + D2 + Conclusão retomando a tese.",
                    mentorTip = "Dica do Mentor: organize argumentos objetivos com repertório pertinente ao tema e revise concordância, crase e pontuação antes de finalizar."
                )
            }
        }
    }

    private val proposal2027 = EssayProposalSpec(
        examId = EXAM_ID_2027,
        year = 2027,
        displayTitle = "EAOAP 2027",
        badgeLabel = "PROPOSTA OFICIAL · EAOAP 2027",
        officialTheme = "O PAPEL DA TECNOLOGIA NACIONAL E DA FORÇA AÉREA BRASILEIRA NA PRESERVAÇÃO DO PATRIMÔNIO AMBIENTAL BRASILEIRO",
        genre = "Dissertativo-argumentativo em prosa",
        maxLines = 30,
        formatRequirements = "Texto dissertativo-argumentativo em prosa · Norma-padrão · Mínimo 15 e máximo 30 linhas.",
        cardTitle = "Texto Motivador Oficial — Aerovisão nº 280",
        cardSubtitle = "\"O Poder do KC-390 Millennium no Combate aos Incêndios Florestais\"",
        motivatingTexts = listOf(
            EssayMotivatingText(
                label = "TEXTO MOTIVADOR",
                title = "O Poder do KC-390 Millennium no Combate aos Incêndios Florestais",
                subtitleOrLead = "Tenente jornalista Mônica Lopes — Revista Aerovisão nº 280 (Texto adaptado).",
                paragraphs = listOf(
                    EssayMotivatingParagraph(
                        body = "“Em razão, principalmente, da sua capacidade e versatilidade, a aeronave foi crucial para preservar a biodiversidade em dois grandes biomas brasileiros, o Pantanal e a Amazônia, além de ajudar a controlar os focos de incêndio na região de Ribeirão Preto (SP).” — Tenente jornalista Mônica Lopes (Texto adaptado).",
                        isItalic = true
                    ),
                    EssayMotivatingParagraph(
                        body = "O Brasil enfrenta desafios recorrentes com incêndios florestais em áreas como o Pantanal e a Amazônia. Para proteger a biodiversidade, as comunidades locais e mitigar os impactos ambientais, a Força Aérea Brasileira (FAB) conta com um aliado poderoso: a aeronave KC-390 Millennium, operada pelo Primeiro Grupo de Transporte de Tropa (1º GTT) – Esquadrão Zeus. Equipado com o Sistema Modular Aerotransportável de Combate a Incêndios (MAFFS), o vetor tem demonstrado grande eficiência em missões complexas."
                    ),
                    EssayMotivatingParagraph(
                        body = "Desenvolvido pela Embraer em parceria com a FAB, o KC-390 Millennium tem capacidade de carga de até 26 toneladas e pode operar em pistas não pavimentadas e de difícil acesso. Na Operação Pantanal II (julho a setembro), lançou mais de 1,18 milhão de litros de água e retardante; na Amazônia (Operação Tucumã, outubro), foram 264.000 litros; e em Ribeirão Preto (SP), 60.000 litros."
                    ),
                    EssayMotivatingParagraph(
                        body = "O sistema MAFFS lança até 12.000 litros em uma única descarga de 7 segundos (ou fracionados em até três lançamentos), com abastecimento e preparação em cerca de 30 minutos. O KC-390 incorpora ainda sistema de controle eletrônico de voo (fly-by-wire) e modernos sistemas de comunicação e navegação integrados a órgãos ambientais e bombeiros."
                    )
                )
            )
        ),
        attentionBullets = emptyList(),
        editorPlaceholder = "Estruture em 4 parágrafos: Introdução com tese clara + D1 (soberania e indústria aeroespacial nacional) + D2 (integração tecnológica e proteção de biomas pela FAB) + Conclusão propositiva.",
        mentorTip = "Dica do Mentor: estruture em 4 parágrafos (Introdução com tese explícita + D1 sobre soberania e tecnologia nacional/Embraer + D2 sobre atuação estratégica da FAB integrada a órgãos ambientais + Conclusão retomando a tese). Evite copiar trechos do texto motivador."
    )

    private val proposal2026 = EssayProposalSpec(
        examId = EXAM_ID_2026,
        year = 2026,
        displayTitle = "EAOAP 2026",
        badgeLabel = "PROPOSTA OFICIAL · EAOAP 2026",
        officialTheme = "A EXCESSIVA EXPOSIÇÃO ÀS REDES SOCIAIS E SEUS IMPACTOS NO DESEMPENHO EDUCACIONAL",
        genre = "Dissertativo-argumentativo",
        maxLines = 30,
        formatRequirements = "Texto dissertativo-argumentativo · Modalidade formal da Língua Portuguesa · Máximo 30 linhas (meta 15–30).",
        cardTitle = "Textos Motivadores Oficiais — Prova EAOAP 2026",
        cardSubtitle = "Texto I (Agência O Globo, 2022) · Texto II (Atualidades, 2024)",
        motivatingTexts = listOf(
            EssayMotivatingText(
                label = "TEXTO I",
                title = "Como as redes sociais atuam no cérebro e viciam jovens em seus vídeos curtos",
                subtitleOrLead = "Estudo mostrou que a rede social ativa áreas ligadas à sensação de prazer, e especialistas explicam que esse resultado rápido dificulta a mudança de foco para atividades mais complexas. — Texto adaptado, Agência O Globo, 5 de abril de 2022.",
                paragraphs = listOf(
                    EssayMotivatingParagraph(
                        heading = "O poder do algoritmo",
                        body = "Com vídeos curtos de cerca de 15 segundos, edições aceleradas e músicas cativantes, algumas plataformas se tornaram os aplicativos mais baixados de 2021, ultrapassando bilhões de usuários. Jovens passam horas nessas plataformas, e um estudo da Universidade Zhejiang, na China, revelou o motivo. Publicado na revista NeuroImage, o estudo analisou ressonâncias magnéticas cerebrais de 30 participantes assistindo a dois tipos de vídeos: os personalizados pelo algoritmo e os genéricos. Apenas os vídeos personalizados ativaram a área tegmental ventral (ATV), centro dopaminérgico do cérebro responsável pela sensação de prazer. A liberação de dopamina reforça o desejo de consumir mais conteúdo, criando um ciclo de repetição. O cérebro tende a priorizar comportamentos que trazem prazer instantâneo em detrimento de atividades que demandam mais esforço."
                    ),
                    EssayMotivatingParagraph(
                        heading = "Atração e impacto nos jovens",
                        body = "Outro estudo da Universidade Zhejiang, em parceria com a Texas A&M, entrevistou 1.051 usuários de certa plataforma sobre os motivos do uso da rede. As quatro principais respostas foram: autoapresentação socialmente gratificante, tendência, vício escapista e novidade."
                    ),
                    EssayMotivatingParagraph(
                        heading = "Algoritmo e crescimento",
                        body = "Diferente de outras plataformas, há redes sociais que possuem páginas personalizadas, onde o algoritmo exibe conteúdos com base nas interações do usuário. Esse sistema altamente personalizado impulsionou o crescimento dessas plataformas, especialmente no Brasil, um dos maiores mercados consumidores. Essas redes atraem principalmente a geração Z, com uma grande parcela dos usuários tendo menos de 30 anos. Apesar da restrição etária para menores de 13 anos, crianças frequentemente acessam essas plataformas por meio de contas falsas ou de familiares."
                    ),
                    EssayMotivatingParagraph(
                        heading = "Saúde mental e desafios",
                        body = "O formato das redes sociais pode reforçar a percepção de uma vida acelerada e simples, prejudicando o desenvolvimento social de jovens mais introvertidos. O cérebro ainda está em desenvolvimento até cerca dos 25 anos, tornando jovens mais suscetíveis aos efeitos das redes sociais. Apesar disso, pode ter impactos positivos, como reduzir a sensação de solidão, desde que acompanhado de políticas de saúde mental."
                    )
                )
            ),
            EssayMotivatingText(
                label = "TEXTO II",
                title = "O impacto das redes sociais no desempenho escolar do seu filho",
                subtitleOrLead = "Vivemos em uma era onde a conectividade é a norma; mas essa presença constante nas redes pode trazer consequências para o desenvolvimento e o desempenho. — Texto adaptado, Atualidades, 12 de agosto de 2024.",
                paragraphs = listOf(
                    EssayMotivatingParagraph(
                        body = "Nos dias atuais, é impossível ignorar a influência das redes sociais na vida de nossos filhos. Muitos pais podem não ter noção da força e do impacto que essas plataformas têm no cotidiano dos adolescentes, mas, esse universo virtual, tão presente e aparentemente inofensivo, pode esconder desafios que afetam diretamente o desempenho escolar."
                    ),
                    EssayMotivatingParagraph(
                        body = "Os adolescentes de hoje vivem conectados em plataformas de redes sociais. Eles passam horas navegando, interagindo e consumindo conteúdo. Esse comportamento, embora seja considerado normal nos tempos atuais, merece atenção. As redes sociais oferecem um ambiente de socialização e informação, mas também podem ser uma fonte de distração e, em casos extremos, de problemas emocionais e sociais."
                    )
                )
            )
        ),
        attentionBullets = listOf(
            "Assuma um posicionamento sobre o tema sem se desviar do assunto;",
            "Privilegie a clareza, a concisão e a coerência na exposição do pensamento;",
            "Apresente argumentos convincentes que fundamentem seu ponto de vista."
        ),
        editorPlaceholder = "Estruture em 4 parágrafos: Introdução com tese clara + D1 (algoritmos de recompensa imediata e fragmentação da atenção/estudo profundo) + D2 (impactos socioemocionais, sono e mediação familiar/escolar) + Conclusão retomando a tese com medidas de letramento digital.",
        mentorTip = "Dica do Mentor: evite o lugar-comum de apenas 'condenar a tecnologia'. Conecte a arquitetura algorítmica de vídeos curtos (recompensa dopaminérgica instantânea) à queda da capacidade de foco sustentado exigida na aprendizagem, equilibrando papel da família, escola e educação digital."
    )
}
