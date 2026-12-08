package com.glowmodest.partnerstore.payments;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.*;
import org.springframework.web.server.ResponseStatusException;
import org.slf4j.LoggerFactory;
import java.util.Map;
@RestControllerAdvice(assignableTypes = {PaymentController.class, AdminOrdersController.class, com.glowmodest.partnerstore.benefits.PartnerDiscountController.class})
public class PaymentErrorHandler {
 @ExceptionHandler(ResponseStatusException.class)
 public ResponseEntity<Map<String,String>> expected(ResponseStatusException ex) {
  return ResponseEntity.status(ex.getStatusCode()).body(Map.of("message", ex.getReason() == null ? "Paiement refusé." : ex.getReason()));
 }
 @ExceptionHandler(Exception.class)
 public ResponseEntity<Map<String,String>> unexpected(Exception ex) {
  LoggerFactory.getLogger(PaymentErrorHandler.class).error("Erreur lors du traitement de la commande", ex);
  return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of("message", "Impossible de traiter la commande. Vérifie les logs du Partner Store."));
 }
}
