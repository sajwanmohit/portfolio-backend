
package com.mohit.portfolio_backend.controller.Public;

import com.mohit.portfolio_backend.dto.ContactRequest;
import com.mohit.portfolio_backend.entity.Contact;
import com.mohit.portfolio_backend.service.ContactService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/public/contacts")
@RequiredArgsConstructor
public class ContactController {

    private final ContactService contactService;

    @PostMapping
    public Contact sendMessage(
            @Valid @RequestBody ContactRequest request) {

        log.info("Public contact form submission received");

        Contact contact = contactService.save(request);

        log.info("Public contact form submission processed successfully");

        return contact;
    }
}
