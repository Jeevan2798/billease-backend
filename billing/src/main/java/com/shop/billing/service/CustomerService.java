package com.shop.billing.service;

import com.shop.billing.dto.request.CustomerRequest;
import com.shop.billing.dto.response.CustomerResponse;
import com.shop.billing.entity.Customer;
import com.shop.billing.entity.Shop;
import com.shop.billing.entity.User;
import com.shop.billing.exception.BusinessException;
import com.shop.billing.exception.ResourceNotFoundException;
import com.shop.billing.repository.CustomerRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class CustomerService {

    private final CustomerRepository customerRepository;
    private final ShopService        shopService;
    private final RoleGuard          roleGuard;
    private final AuditLogService    auditLogService;

    public CustomerResponse createCustomer(CustomerRequest request) {
        log.info("createCustomer: shopId={} name={}", request.getShopId(), request.getName());
        // Both ADMIN and STAFF can create customers (needed for billing flow)
        User requester = roleGuard.requireActiveUser(request.getPerformedByUserId());
        roleGuard.requireSameShop(requester, request.getShopId());

        if (request.getPhone() != null && !request.getPhone().isBlank()
                && customerRepository.existsByPhoneAndShopId(
                        request.getPhone(), request.getShopId())) {
            throw new BusinessException(
                    "Customer with phone " + request.getPhone()
                    + " already exists in this shop");
        }

        Shop shop = shopService.findById(request.getShopId());
        Customer customer = Customer.builder()
                .name(request.getName())
                .phone(request.getPhone())
                .address(request.getAddress())
                .outstandingCredit(BigDecimal.ZERO)
                .shop(shop)
                .createdBy(requester)
                .active(true)
                .build();
        CustomerResponse resp = toResponse(customerRepository.save(customer));
        auditLogService.log("CUSTOMER_CREATE",
                "Customer added: " + resp.getName(),
                request.getPerformedByUserId(), null, request.getShopId(), "CUSTOMER", resp.getId(), "system");
        return resp;
    }

    public List<CustomerResponse> getCustomersByShop(Long shopId) {
        log.debug("getCustomersByShop: shopId={}", shopId);
        shopService.findById(shopId);
        return customerRepository.findByShopIdAndActiveTrue(shopId)
                .stream().map(this::toResponse).collect(Collectors.toList());
    }

    public List<CustomerResponse> getCustomersWithPendingDues(Long shopId) {
        shopService.findById(shopId);
        return customerRepository.findCustomersWithPendingDues(shopId)
                .stream().map(this::toResponse).collect(Collectors.toList());
    }

    public CustomerResponse getCustomerById(Long id) {
        return toResponse(findById(id));
    }

    public CustomerResponse updateCustomer(Long id, CustomerRequest request) {
        log.info("updateCustomer: id={}", id);
        // Both ADMIN and STAFF can update customer details
        User requester = roleGuard.requireActiveUser(request.getPerformedByUserId());

        Customer customer = findById(id);
        roleGuard.requireSameShop(requester, customer.getShop().getId());

        customer.setName(request.getName());
        customer.setPhone(request.getPhone());
        customer.setAddress(request.getAddress());
        customer.setUpdatedBy(requester);
        return toResponse(customerRepository.save(customer));
    }

    public Customer findById(Long id) {
        return customerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Customer not found with id: " + id));
    }

    public CustomerResponse toResponse(Customer customer) {
        return CustomerResponse.builder()
                .id(customer.getId())
                .name(customer.getName())
                .phone(customer.getPhone())
                .address(customer.getAddress())
                .outstandingCredit(customer.getOutstandingCredit())
                .shopId(customer.getShop().getId())
                .active(customer.isActive())
                .createdAt(customer.getCreatedAt())
                .build();
    }
}
