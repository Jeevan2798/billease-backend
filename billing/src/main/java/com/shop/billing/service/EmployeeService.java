package com.shop.billing.service;

import com.shop.billing.dto.request.EmployeeExitRequest;
import com.shop.billing.dto.request.EmployeeRequest;
import com.shop.billing.dto.response.EmployeeResponse;
import com.shop.billing.entity.Employee;
import com.shop.billing.entity.Shop;
import com.shop.billing.exception.BusinessException;
import com.shop.billing.exception.ResourceNotFoundException;
import com.shop.billing.repository.EmployeeRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Service
@Slf4j
@RequiredArgsConstructor
public class EmployeeService {

    private final EmployeeRepository employeeRepository;
    private final ShopService         shopService;
    private final RoleGuard           roleGuard;
    private final AuditLogService      auditLogService;

    @Transactional
    public EmployeeResponse addEmployee(EmployeeRequest req) {
        log.info("addEmployee: shopId={} name={}", req.getShopId(), req.getName());
        roleGuard.requireAdmin(req.getPerformedByUserId());
        Shop shop = shopService.findById(req.getShopId());

        if (req.getPhone() != null && !req.getPhone().isBlank()
                && employeeRepository.existsByPhoneAndShopIdAndActiveTrue(req.getPhone(), shop.getId())) {
            throw new BusinessException("An active employee with phone '" + req.getPhone() + "' already exists in this shop.");
        }

        Employee emp = Employee.builder()
                .name(req.getName()).phone(req.getPhone())
                .role(req.getRole()).monthlySalary(req.getMonthlySalary())
                .joinDate(req.getJoinDate() != null ? req.getJoinDate() : LocalDate.now())
                .shop(shop).active(true).build();

        EmployeeResponse resp = toResponse(employeeRepository.save(emp));
        auditLogService.log("EMPLOYEE_ADD",
                "Employee added: " + resp.getName() + " role=" + resp.getRole(),
                req.getPerformedByUserId(), null, req.getShopId(), "EMPLOYEE", resp.getId(), "system");
        return resp;
    }

    public List<EmployeeResponse> getActiveEmployees(Long shopId) {
        return employeeRepository.findByShopIdAndActiveTrue(shopId)
                .stream().map(this::toResponse).collect(Collectors.toList());
    }

    public List<EmployeeResponse> getAllEmployees(Long shopId) {
        return employeeRepository.findByShopId(shopId)
                .stream().map(this::toResponse).collect(Collectors.toList());
    }

    @Transactional
    public EmployeeResponse updateEmployee(Long id, EmployeeRequest req) {
        log.info("updateEmployee: id={}", id);
        roleGuard.requireAdmin(req.getPerformedByUserId());
        Employee emp = findById(id);
        if (req.getName() != null)          emp.setName(req.getName());
        if (req.getPhone() != null)         emp.setPhone(req.getPhone());
        if (req.getRole() != null)          emp.setRole(req.getRole());
        if (req.getMonthlySalary() != null) emp.setMonthlySalary(req.getMonthlySalary());
        return toResponse(employeeRepository.save(emp));
    }

    @Transactional
    public EmployeeResponse markExit(Long id, EmployeeExitRequest req) {
        log.info("markExit: employeeId={}", id);
        roleGuard.requireAdmin(req.getPerformedByUserId());
        Employee emp = findById(id);
        emp.setActive(false);
        emp.setExitDate(req.getExitDate() != null ? req.getExitDate() : LocalDate.now());
        emp.setExitReason(req.getExitReason());
        EmployeeResponse exitResp = toResponse(employeeRepository.save(emp));
        auditLogService.log("EMPLOYEE_EXIT",
                "Employee exited: " + exitResp.getName() + " reason=" + req.getExitReason(),
                req.getPerformedByUserId(), null, exitResp.getShopId(), "EMPLOYEE", exitResp.getId(), "system");
        return exitResp;
    }

    public Employee findById(Long id) {
        return employeeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found: " + id));
    }

    private EmployeeResponse toResponse(Employee e) {
        return EmployeeResponse.builder()
                .id(e.getId()).name(e.getName()).phone(e.getPhone())
                .role(e.getRole()).monthlySalary(e.getMonthlySalary())
                .joinDate(e.getJoinDate()).exitDate(e.getExitDate())
                .exitReason(e.getExitReason()).shopId(e.getShop().getId())
                .active(e.isActive()).createdAt(e.getCreatedAt()).build();
    }
}
