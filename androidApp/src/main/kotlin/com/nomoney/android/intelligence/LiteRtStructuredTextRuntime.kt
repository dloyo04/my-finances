package com.nomoney.android.intelligence

import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Content
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.ai.edge.litertlm.LogSeverity
import com.google.ai.edge.litertlm.ResponseFormat
import com.google.ai.edge.litertlm.SamplerConfig
import com.google.ai.edge.litertlm.SpeculativeDecodingConfig
import com.google.ai.edge.litertlm.SpeculativeDecodingMode
import com.google.ai.edge.litertlm.ThinkingConfig
import com.nomoney.ingestion.domain.StructuredTextRuntime
import java.io.File
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.withTimeoutOrNull

/** One isolated conversation, no tools, no persistent prompt history, no network. */
internal class LiteRtStructuredTextRuntime(
    private val model: File,
    private val cache: File,
    private val maxNumTokens: Int = 2048,
    private val timeoutMs: Long = 20_000L,
) : StructuredTextRuntime {
    override suspend fun generateJson(prompt: String, schema: String): String {
        // Cold loads cost time but avoid resident RAM, stale conversation state and
        // cross-profile prompt caches. No engine survives its caller.
        val constrainedPrompt = "$prompt\nEsquema JSON: $schema"
        require(constrainedPrompt.length <= 12_000) { "Prompt exceeds local input limit" }
        Engine.setNativeMinLogSeverity(LogSeverity.FATAL)
        cache.mkdirs()
        return Engine(
            EngineConfig(
                modelPath = model.absolutePath,
                backend = Backend.CPU(),
                maxNumTokens = maxNumTokens,
                cacheDir = cache.absolutePath,
                speculativeDecodingConfig = SpeculativeDecodingConfig(mode = SpeculativeDecodingMode.OFF),
            ),
        ).use { engine ->
            engine.initialize()
            engine.createConversation(
                ConversationConfig(
                    enableResponseFormat = true,
                    speculativeDecodingConfig = SpeculativeDecodingConfig(mode = SpeculativeDecodingMode.OFF),
                    samplerConfig = SamplerConfig(topK = 1, topP = 1.0, temperature = 0.0),
                    thinkingConfig = ThinkingConfig(enableThinking = false),
                ),
            ).use { conversation ->
                val result = StringBuilder()
                val complete = withTimeoutOrNull(timeoutMs) {
                    conversation.sendMessageAsync(
                        constrainedPrompt,
                        responseFormat = ResponseFormat.json(schema),
                        thinkingConfig = ThinkingConfig(enableThinking = false),
                        maxOutputToken = 256,
                    ).collect { message ->
                        for (part in message.contents.contents) {
                            if (part is Content.Text) {
                                result.append(part.text)
                                require(result.length <= 4096) { "Model output exceeds local response limit" }
                            }
                        }
                    }
                    true
                }
                check(complete == true) { "Local model generation timed out" }
                result.toString()
            }
        }
    }

    override suspend fun close() = Unit
}
