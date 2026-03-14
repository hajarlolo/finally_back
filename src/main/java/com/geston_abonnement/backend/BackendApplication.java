package com.geston_abonnement.backend;

import com.geston_abonnement.backend.thread.SubscriptionMonitorThread;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ApplicationContext;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

@SpringBootApplication
@EnableJpaAuditing
@org.springframework.scheduling.annotation.EnableScheduling
public class BackendApplication {

	public static void main(String[] args) {
		ApplicationContext context = SpringApplication.run(BackendApplication.class, args);
		
		// Start the subscription monitor thread
		SubscriptionMonitorThread monitorThread = context.getBean(SubscriptionMonitorThread.class);
		Thread thread = new Thread(monitorThread, "SubscriptionMonitorThread");
		thread.setDaemon(true); // Set as daemon thread
		thread.start();
		
		System.out.println("✅ Subscription Monitor Thread started successfully");
	}

}
