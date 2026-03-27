package com.shop.billing.service;

import com.shop.billing.entity.*;
import com.shop.billing.exception.AccessDeniedException;
import com.shop.billing.repository.*;
import com.shop.billing.entity.Employee;
import com.shop.billing.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Central request validation service.
 *
 * Every endpoint — GET or write — that accesses shop-scoped data MUST call one of these
 * methods. They enforce three checks in one call:
 *
 *   1. User exists and is active
 *   2. User has the required role (any active user OR admin)
 *   3. User belongs to the same shop as the resource being accessed
 *
 * For endpoints with a shopId in the URL path  → use requireAnyActiveUser(userId, shopId)
 * For endpoints with a resource ID in the URL  → use requireAnyActiveUserForResource(...)
 *   which resolves the shop from the resource itself, so tampered shopIds in the body
 *   or query string have no effect.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RequestValidator {

    private final RoleGuard              roleGuard;
    private final CustomerRepository     customerRepository;
    private final ProductRepository      productRepository;
    private final BillRepository         billRepository;
    private final QuotationRepository    quotationRepository;
    private final SupplierRepository     supplierRepository;
    private final SupplierPurchaseRepository supplierPurchaseRepository;
    private final UserRepository         userRepository;
    private final com.shop.billing.repository.EmployeeRepository employeeRepository;

    // ── Shop-scoped read (shopId in URL path) ─────────────────────────────────

    /** Any active ADMIN or STAFF — but only for their own shop. */
    public User requireAnyActiveUser(Long requestedByUserId, Long shopId) {
        User user = roleGuard.requireActiveUser(requestedByUserId);
        enforceShopMatch(user, shopId);
        return user;
    }

    /** ADMIN only — but only for their own shop. */
    public User requireAdminRead(Long requestedByUserId, Long shopId) {
        User user = roleGuard.requireAdmin(requestedByUserId);
        enforceShopMatch(user, shopId);
        return user;
    }

    // ── Resource-scoped read (resource ID in URL, no shopId in path) ──────────
    // These resolve the shop from the resource itself, making it impossible to
    // tamper the shop by sending a different shopId in the request.

    /** Verify active user belongs to the same shop as the given customer. */
    public User requireAnyActiveUserForCustomer(Long requestedByUserId, Long customerId) {
        User user = roleGuard.requireActiveUser(requestedByUserId);
        Customer customer = customerRepository.findById(customerId)
            .orElseThrow(() -> new ResourceNotFoundException("Customer not found: " + customerId));
        enforceShopMatch(user, customer.getShop().getId());
        return user;
    }

    /** Verify active user belongs to the same shop as the given product. */
    public User requireAnyActiveUserForProduct(Long requestedByUserId, Long productId) {
        User user = roleGuard.requireActiveUser(requestedByUserId);
        Product product = productRepository.findById(productId)
            .orElseThrow(() -> new ResourceNotFoundException("Product not found: " + productId));
        enforceShopMatch(user, product.getShop().getId());
        return user;
    }

    /** Verify active user belongs to the same shop as the given bill. */
    public User requireAnyActiveUserForBill(Long requestedByUserId, Long billId) {
        User user = roleGuard.requireActiveUser(requestedByUserId);
        Bill bill = billRepository.findById(billId)
            .orElseThrow(() -> new ResourceNotFoundException("Bill not found: " + billId));
        enforceShopMatch(user, bill.getShop().getId());
        return user;
    }

    /** Verify active user belongs to the same shop as the given quotation. */
    public User requireAnyActiveUserForQuotation(Long requestedByUserId, Long quotationId) {
        User user = roleGuard.requireActiveUser(requestedByUserId);
        Quotation quotation = quotationRepository.findById(quotationId)
            .orElseThrow(() -> new ResourceNotFoundException("Quotation not found: " + quotationId));
        enforceShopMatch(user, quotation.getShop().getId());
        return user;
    }

    /** Verify admin belongs to the same shop as the given supplier. */
    public User requireAdminReadForSupplier(Long requestedByUserId, Long supplierId) {
        User user = roleGuard.requireAdmin(requestedByUserId);
        Supplier supplier = supplierRepository.findById(supplierId)
            .orElseThrow(() -> new ResourceNotFoundException("Supplier not found: " + supplierId));
        enforceShopMatch(user, supplier.getShop().getId());
        return user;
    }

    /** Verify admin belongs to the same shop as the given supplier purchase. */
    public User requireAdminReadForSupplierPurchase(Long requestedByUserId, Long purchaseId) {
        User user = roleGuard.requireAdmin(requestedByUserId);
        SupplierPurchase purchase = supplierPurchaseRepository.findById(purchaseId)
            .orElseThrow(() -> new ResourceNotFoundException("Supplier purchase not found: " + purchaseId));
        enforceShopMatch(user, purchase.getShop().getId());
        return user;
    }

    /**
     * Verify active user belongs to the same shop as the target user.
     * Used for GET /api/users/{id} — a user can look up themselves or
     * an admin can look up any user in their shop.
     */
    public User requireAnyActiveUserForUser(Long requestedByUserId, Long targetUserId) {
        User requester = roleGuard.requireActiveUser(requestedByUserId);
        User target = userRepository.findById(targetUserId)
            .orElseThrow(() -> new ResourceNotFoundException("User not found: " + targetUserId));
        // A user can always look up themselves
        if (requestedByUserId.equals(targetUserId)) return requester;
        // Otherwise must be same shop
        enforceShopMatch(requester, target.getShop().getId());
        return requester;
    }

    // ── No-shopId overloads (kept for payment by customer/bill) ───────────────

    /**
     * For GET /api/payments/customer/{customerId} and /bill/{billId}:
     * resolve shop from the customer/bill, then cross-check.
     */
    public User requireAnyActiveUserForPaymentByCustomer(Long requestedByUserId, Long customerId) {
        User user = roleGuard.requireActiveUser(requestedByUserId);
        Customer customer = customerRepository.findById(customerId)
            .orElseThrow(() -> new ResourceNotFoundException("Customer not found: " + customerId));
        enforceShopMatch(user, customer.getShop().getId());
        return user;
    }

    public User requireAnyActiveUserForPaymentByBill(Long requestedByUserId, Long billId) {
        User user = roleGuard.requireActiveUser(requestedByUserId);
        Bill bill = billRepository.findById(billId)
            .orElseThrow(() -> new ResourceNotFoundException("Bill not found: " + billId));
        enforceShopMatch(user, bill.getShop().getId());
        return user;
    }

    /** Verify active user belongs to the same shop as the given employee. */
    public User requireAnyActiveUserForEmployee(Long requestedByUserId, Long employeeId) {
        User user = roleGuard.requireActiveUser(requestedByUserId);
        Employee employee = employeeRepository.findById(employeeId)
            .orElseThrow(() -> new ResourceNotFoundException("Employee not found: " + employeeId));
        enforceShopMatch(user, employee.getShop().getId());
        return user;
    }

    // ── Core enforcement ───────────────────────────────────────────────────────

    private void enforceShopMatch(User user, Long resourceShopId) {
        if (user.getShop() == null) {
            throw new AccessDeniedException("Your account is not associated with any shop.");
        }
        if (!user.getShop().getId().equals(resourceShopId)) {
            throw new AccessDeniedException(
                "Access denied. You are not authorised to access data for shop id: "
                + resourceShopId + ". Your shop id is: " + user.getShop().getId() + ".");
        }
    }
}
