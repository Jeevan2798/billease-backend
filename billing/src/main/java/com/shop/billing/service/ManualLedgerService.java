package com.shop.billing.service;

import com.shop.billing.dto.request.ManualLedgerEntryRequest;
import com.shop.billing.dto.response.ManualLedgerEntryResponse;
import com.shop.billing.entity.Customer;
import com.shop.billing.entity.ManualLedgerEntry;
import com.shop.billing.entity.User;
import com.shop.billing.exception.BusinessException;
import com.shop.billing.repository.CustomerRepository;
import com.shop.billing.repository.ManualLedgerEntryRepository;
import com.shop.billing.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@Slf4j
@RequiredArgsConstructor
public class ManualLedgerService {

    private final ManualLedgerEntryRepository repo;
    private final CustomerRepository           customerRepository;
    private final RoleGuard                    roleGuard;

    @Transactional
    public ManualLedgerEntryResponse addEntry(ManualLedgerEntryRequest req) {
        log.info("manualLedger.addEntry: customerId={} type={} amount={}", req.getCustomerId(), req.getEntryType(), req.getAmount());
        log.info("manualLedger: customerId={} type={} amount={}", req.getCustomerId(), req.getEntryType(), req.getAmount());
        User actor = roleGuard.requireAdmin(req.getCreatedByUserId());

        Customer customer = customerRepository.findById(req.getCustomerId())
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found: " + req.getCustomerId()));

        // Update customer outstanding credit based on entry type
        if ("DEBIT".equals(req.getEntryType())) {
            // Customer owes more money
            customer.setOutstandingCredit(customer.getOutstandingCredit().add(req.getAmount()));
        } else if ("CREDIT".equals(req.getEntryType())) {
            // Customer paid / credit applied
            customer.setOutstandingCredit(
                customer.getOutstandingCredit().subtract(req.getAmount()).max(java.math.BigDecimal.ZERO));
        } else {
            throw new BusinessException("Entry type must be DEBIT or CREDIT");
        }
        customerRepository.save(customer);

        ManualLedgerEntry entry = ManualLedgerEntry.builder()
                .customer(customer).shop(customer.getShop())
                .entryDate(req.getEntryDate()).entryType(req.getEntryType())
                .amount(req.getAmount()).description(req.getDescription())
                .reference(req.getReference()).createdBy(actor).build();

        return toResponse(repo.save(entry));
    }

    @Transactional
    public void deleteEntry(Long id, Long requestedByUserId) {
        log.info("deleteManualLedger: id={}", id);
        roleGuard.requireAdmin(requestedByUserId);
        ManualLedgerEntry entry = repo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Entry not found: " + id));

        // Reverse the outstanding credit effect
        Customer customer = entry.getCustomer();
        if ("DEBIT".equals(entry.getEntryType())) {
            customer.setOutstandingCredit(
                customer.getOutstandingCredit().subtract(entry.getAmount()).max(java.math.BigDecimal.ZERO));
        } else {
            customer.setOutstandingCredit(customer.getOutstandingCredit().add(entry.getAmount()));
        }
        customerRepository.save(customer);
        repo.delete(entry);
    }

    public List<ManualLedgerEntryResponse> getByCustomer(Long customerId) {
        return repo.findByCustomerIdOrderByEntryDateAsc(customerId)
                .stream().map(this::toResponse).collect(Collectors.toList());
    }

    private ManualLedgerEntryResponse toResponse(ManualLedgerEntry e) {
        return ManualLedgerEntryResponse.builder()
                .id(e.getId())
                .customerId(e.getCustomer().getId())
                .customerName(e.getCustomer().getName())
                .entryDate(e.getEntryDate()).entryType(e.getEntryType())
                .amount(e.getAmount()).description(e.getDescription())
                .reference(e.getReference())
                .shopId(e.getShop().getId())
                .createdAt(e.getCreatedAt()).build();
    }
}
