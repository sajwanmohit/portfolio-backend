
package com.mohit.portfolio_backend.controller.Admin;

import com.mohit.portfolio_backend.entity.Contact;
import com.mohit.portfolio_backend.service.ContactService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/admin/contacts")
@RequiredArgsConstructor
public class AdminContactController {

    private final ContactService contactService;

    @GetMapping
    public Page<Contact> getContacts(
            @ParameterObject Pageable pageable,
            @RequestParam(required = false) String search
    ) {
        log.info("Admin request received to fetch contacts");

        Page<Contact> contacts = contactService.getContacts(pageable, search);

        log.info("Admin contacts fetched successfully. Total records: {}", contacts.getTotalElements());

        return contacts;
    }

    @DeleteMapping("/{id}")
    public void deleteContact(@PathVariable Long id) {
        log.info("Admin request received to delete contact with id: {}", id);

        contactService.delete(id);

        log.info("Contact deleted successfully with id: {}", id);
    }
}
