package com.crickee.controller;

import com.crickee.dto.AuctionDtos.*;
import com.crickee.service.AuctionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

import java.security.Principal;
import java.util.Map;

/**
 * STOMP WebSocket controller for ultra-low-latency bid & RTM submissions directly over WebSocket.
 */
@Controller
public class AuctionWebSocketController {

    private static final Logger log = LoggerFactory.getLogger(AuctionWebSocketController.class);

    private final AuctionService auctionService;
    private final SimpMessagingTemplate messagingTemplate;

    public AuctionWebSocketController(AuctionService auctionService, SimpMessagingTemplate messagingTemplate) {
        this.auctionService = auctionService;
        this.messagingTemplate = messagingTemplate;
    }

    @MessageMapping("/auction/{tournamentId}/bid")
    public void handleBid(@DestinationVariable Long tournamentId, PlaceBidRequest request, Principal principal) {
        if (principal == null) {
            return;
        }
        try {
            auctionService.placeBidForUser(tournamentId, request != null ? request : new PlaceBidRequest(null, null), principal.getName());
        } catch (Exception ex) {
            log.debug("STOMP bid rejected for user {}: {}", principal.getName(), ex.getMessage());
            messagingTemplate.convertAndSendToUser(
                    principal.getName(),
                    "/queue/errors",
                    Map.of("error", ex.getMessage())
            );
        }
    }

    @MessageMapping("/auction/{tournamentId}/rtm")
    public void handleRtm(@DestinationVariable Long tournamentId, RtmDecisionRequest request, Principal principal) {
        if (principal == null || request == null) {
            return;
        }
        try {
            auctionService.submitRtmDecision(tournamentId, request, principal.getName());
        } catch (Exception ex) {
            messagingTemplate.convertAndSendToUser(
                    principal.getName(),
                    "/queue/errors",
                    Map.of("error", ex.getMessage())
            );
        }
    }
}
