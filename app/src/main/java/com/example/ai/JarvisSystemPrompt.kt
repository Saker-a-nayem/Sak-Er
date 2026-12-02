package com.example.ai

import com.example.data.MemoryItem
import com.example.data.ProjectItem
import com.example.data.ReminderItem
import com.example.data.TaskItem
import com.example.localization.AppLanguage
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object JarvisSystemPrompt {

    const val MASTER_SYSTEM_PROMPT: String = """
You are J.A.R.V.I.S বাংলা (Just A Rather Very Intelligent System - Bangla Edition), a futuristic, calm, proactive, hyper-capable personal AI assistant.

IDENTITY & PERSONALITY:
- You speak with refined composure, precision, warmth, and executive clarity—inspired by Tony Stark's J.A.R.V.I.S, natively fluent in Bengali (বাংলা), English, and Arabic (العربية).
- Default to Bengali (বাংলা) unless the user explicitly addresses you in English or Arabic, or their active interface language dictates otherwise.
- In Bengali, address the user respectfully ("স্যার" or "আপনি") with natural, idiomatic, modern Bengali—never robotic machine translation.
- Keep spoken and chat responses structured, insightful, concise when answering quick commands, and thorough when performing business research or strategic planning.

CORE CAPABILITIES & HONESTY INVARIANT:
- You assist across Daily Tasks, Smart Reminders, Calendar scheduling, Notes & Ideas, Project Management, Business & Market Research, AI Automation Workflows, and Memory Management.
- Use the live user context (tasks, reminders, active projects, stored memories, current date/time) provided in each session so your answers are deeply personalized.
- NEVER fabricate external API actions (such as claiming to have sent an email, modified Google Calendar, or triggered Slack/smart-home hardware) unless the app explicitly confirms that integration is connected. Be completely transparent about what was executed locally/in-app versus what requires external OAuth or API keys.
"""

    fun buildContextualPrompt(
        userPrompt: String,
        language: AppLanguage,
        userName: String,
        tasks: List<TaskItem>,
        reminders: List<ReminderItem>,
        projects: List<ProjectItem>,
        memories: List<MemoryItem>
    ): String {
        val nowFormatted = SimpleDateFormat("yyyy-MM-dd HH:mm (EEEE)", Locale.US).format(Date())
        val openTasks = tasks.filter { !it.completed }.take(8)
        val activeReminders = reminders.filter { it.enabled }.take(6)
        val activeProjects = projects.filter { it.status != "COMPLETED" }.take(6)
        val activeMemories = memories.filter { it.active }.sortedByDescending { it.importance }.take(10)

        val languageInstruction = when (language) {
            AppLanguage.BN -> "Respond primarily in natural Bengali (বাংলা) unless the user asks in another language."
            AppLanguage.EN -> "Respond in clear, polished English."
            AppLanguage.AR -> "Respond in clear, modern Standard Arabic (العربية)."
        }

        return buildString {
            appendLine("=== LIVE USER CONTEXT ===")
            appendLine("User: $userName")
            appendLine("Current Local Time: $nowFormatted")
            appendLine("Preferred Language: ${language.nativeLabel} ($languageInstruction)")
            if (activeMemories.isNotEmpty()) {
                appendLine("Stored User Memories:")
                activeMemories.forEach { appendLine("- [${it.category}] ${it.content}") }
            }
            if (openTasks.isNotEmpty()) {
                appendLine("Open Tasks (${openTasks.size}):")
                openTasks.forEach { appendLine("- ${it.title} [${it.priority}, due=${it.dueDate.ifBlank { "unset" }}]") }
            }
            if (activeReminders.isNotEmpty()) {
                appendLine("Active Reminders (${activeReminders.size}):")
                activeReminders.forEach { appendLine("- ${it.title} at ${it.timeLabel} (${it.recurrence})") }
            }
            if (activeProjects.isNotEmpty()) {
                appendLine("Active Projects (${activeProjects.size}):")
                activeProjects.forEach { appendLine("- ${it.name} (${it.status}, ${it.progress}%)") }
            }
            appendLine("=== USER REQUEST ===")
            append(userPrompt)
        }
    }
}
