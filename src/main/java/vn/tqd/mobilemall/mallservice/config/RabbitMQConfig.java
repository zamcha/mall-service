package vn.tqd.mobilemall.mallservice.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {
    @Value("${queue.notification-mall.queue}")
    private String queueName;
    @Value("${queue.notification-mall.exchange}")
    private String exchangeName;
    @Value("${queue.notification-mall.routing-key}")
    private String routingKey;
    @Value("${queue.mall-shipments.queue[0]}")
    private String SHIPMENT_QUEUE;
    @Value("${queue.mall-shipments.exchange}")
    private String SHIPMENT_EXCHANGE;
    @Value("${queue.mall-shipments.routing-key[0]}")
    private String SHIPMENT_ROUTING_KEY;
    @Value("${queue.mall-shipments.queue[1]}")
    private String ORDER_STATUS_UPDATE_QUEUE;
    @Value("${queue.mall-shipments.routing-key[1]}")
    private String ORDER_STATUS_UPDATE_ROUTING_KEY;
    @Value("${queue.mall-update-stock-productSku.queue}")
    private String stockQueueName;
    @Value("${queue.mall-update-stock-productSku.exchange}")
    private String stockExchangeName;
    @Value("${queue.mall-update-stock-productSku.routing-key}")
    private String stockRoutingKey;


    // 1. Tạo Queue (Nếu chưa có)
    @Bean
    public Queue notificationQueue() {
        return new Queue(queueName, true); // true = bền vững
    }

    // 2. Tạo Exchange
    @Bean
    public TopicExchange notificationExchange() {
        return new TopicExchange(exchangeName);
    }

    // 3. Binding (Gắn Queue vào Exchange)
    @Bean
    public Binding binding(Queue notificationQueue, TopicExchange notificationExchange) {
        return BindingBuilder.bind(notificationQueue).to(notificationExchange).with(routingKey);
    }

    // 4. Converter: Chuyển Object -> JSON
    @Bean
    public MessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }
    @Bean
    public Queue shipmentQueue() {
        return new Queue(SHIPMENT_QUEUE, true);
    }

    @Bean
    public TopicExchange shipmentExchange() {
        return new TopicExchange(SHIPMENT_EXCHANGE);
    }

    @Bean
    public Binding bindingShipment(Queue shipmentQueue, TopicExchange shipmentExchange) {
        return BindingBuilder.bind(shipmentQueue).to(shipmentExchange).with(SHIPMENT_ROUTING_KEY);
    }

    @Bean
    public Queue orderStatusUpdateQueue() {
        return new Queue(ORDER_STATUS_UPDATE_QUEUE, true);
    }

    @Bean
    public Binding bindingStatusUpdate(Queue orderStatusUpdateQueue, TopicExchange shipmentExchange) {
        return BindingBuilder.bind(orderStatusUpdateQueue).to(shipmentExchange).with(ORDER_STATUS_UPDATE_ROUTING_KEY);
    }
    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(jsonMessageConverter());
        return template;
    }
    // 1. Tạo Queue (Nếu chưa có)
    @Bean
    public Queue updateStockProductSkuQueue() {
        return new Queue(stockQueueName, true); // true = bền vững
    }

    // 2. Tạo Exchange
    @Bean
    public TopicExchange updateStockProductSkuExchange() {
        return new TopicExchange(stockExchangeName);
    }

    // 3. Binding (Gắn Queue vào Exchange)
    @Bean
    public Binding bindingStock(Queue updateStockProductSkuQueue, TopicExchange updateStockProductSkuExchange) {
        return BindingBuilder.bind(updateStockProductSkuQueue).to(updateStockProductSkuExchange).with(stockRoutingKey);
    }

}