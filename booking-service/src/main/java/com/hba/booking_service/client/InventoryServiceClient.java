package com.hba.booking_service.client;

import com.hba.booking_service.response.InventoryResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

@Service
public class InventoryServiceClient {

    @Value("${inventory.service.url}")
    private String inventoryServiceURL;

    public InventoryResponse getInventory(Long eventId){
        RestTemplate restTemplate = new RestTemplate(); //Başka bir service HTTP isteği atmak için
        return restTemplate.getForObject(inventoryServiceURL + "/event/" + eventId, InventoryResponse.class);
    }

}
