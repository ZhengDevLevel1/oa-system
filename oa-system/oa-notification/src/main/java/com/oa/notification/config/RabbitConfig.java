package com.oa.notification.config;

import org.springframework.amqp.core.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {

    public static final String EXCHANGE_NOTIFICATION = "oa.notification.exchange";
    public static final String QUEUE_SYSTEM = "oa.notification.system";
    public static final String QUEUE_APPROVAL = "oa.notification.approval";
    public static final String QUEUE_ATTENDANCE = "oa.notification.attendance";

    @Bean
    public TopicExchange notificationExchange() {
        return new TopicExchange(EXCHANGE_NOTIFICATION);
    }

    @Bean
    public Queue systemQueue() {
        return new Queue(QUEUE_SYSTEM, true);
    }

    @Bean
    public Queue approvalQueue() {
        return new Queue(QUEUE_APPROVAL, true);
    }

    @Bean
    public Queue attendanceQueue() {
        return new Queue(QUEUE_ATTENDANCE, true);
    }

    @Bean
    public Binding systemBinding(TopicExchange exchange, Queue systemQueue) {
        return BindingBuilder.bind(systemQueue).to(exchange).with("notification.system.#");
    }

    @Bean
    public Binding approvalBinding(TopicExchange exchange, Queue approvalQueue) {
        return BindingBuilder.bind(approvalQueue).to(exchange).with("notification.approval.#");
    }

    @Bean
    public Binding attendanceBinding(TopicExchange exchange, Queue attendanceQueue) {
        return BindingBuilder.bind(attendanceQueue).to(exchange).with("notification.attendance.#");
    }
}