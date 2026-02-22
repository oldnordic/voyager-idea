package com.github.oldnordic.voyager

import com.intellij.openapi.project.Project
import com.intellij.openapi.startup.ProjectActivity
import com.intellij.notification.NotificationGroupManager
import com.intellij.notification.NotificationType

/**
 * Startup activity to initialize Voyager when a project opens.
 */
class VoyagerStartupActivity : ProjectActivity {
    
    override suspend fun execute(project: Project) {
        // Initialize the service
        val service = VoyagerService.getInstance(project)
        service.initialize()
        
        // Register notification group
        NotificationGroupManager.getInstance().getNotificationGroup("Voyager")
        
        // Show welcome/info if not initialized
        if (!service.isInitialized()) {
            // Optional: Show notification about initialization
            // Commented out to avoid being annoying
            /*
            NotificationGroupManager.getInstance()
                .getNotificationGroup("Voyager")
                .createNotification(
                    "Voyager: Run 'Initialize Voyager' to start exploring code",
                    NotificationType.INFORMATION
                )
                .notify(project)
            */
        }
    }
}
