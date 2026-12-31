
package com.mohit.portfolio_backend.service.impl;

import com.mohit.portfolio_backend.dto.ContactRequest;
import com.mohit.portfolio_backend.entity.Contact;
import com.mohit.portfolio_backend.repository.ContactRepository;
import com.mohit.portfolio_backend.service.ContactService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ContactServiceImpl implements ContactService {

    private final ContactRepository contactRepository;

    public Contact save(ContactRequest request) {

        log.info("Processing new contact submission");

        Contact contact = Contact.builder()
                .name(request.getName())
                .email(request.getEmail())
                .company(request.getCompany())
                .message(request.getMessage())
                .createdAt(LocalDateTime.now())
                .build();

        Contact savedContact = contactRepository.save(contact);

        log.info("Contact submission saved successfully");

        return savedContact;
    }

    @Override
    public Page<Contact> getContacts(Pageable pageable, String search) {

        if (StringUtils.hasText(search)) {

            log.info("Fetching contacts using search criteria");

            Page<Contact> contacts = contactRepository
                    .findByNameContainingIgnoreCaseOrEmailContainingIgnoreCase(
                            search,
                            search,
                            pageable
                    );

            log.info("Contact search completed. Total records: {}", contacts.getTotalElements());

            return contacts;
        }

        log.info("Fetching all contacts with pagination");

        Page<Contact> contacts = contactRepository.findAll(pageable);

        log.info("Contacts fetched successfully. Total records: {}", contacts.getTotalElements());

        return contacts;
    }

    @Override
    public void delete(Long id) {

        log.info("Processing contact deletion for id: {}", id);

        contactRepository.deleteById(id);

        log.info("Contact deleted successfully with id: {}", id);
    }
}
