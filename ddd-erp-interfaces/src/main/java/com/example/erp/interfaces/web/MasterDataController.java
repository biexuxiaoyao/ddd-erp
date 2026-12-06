package com.example.erp.interfaces.web;

import com.example.erp.application.masterdata.MasterDataService;
import com.example.erp.domain.masterdata.Customer;
import com.example.erp.domain.masterdata.Material;
import com.example.erp.domain.masterdata.Supplier;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** 主数据接口（事务脚本风格的 CRUD）。 */
@RestController
@RequestMapping("/api/master-data")
@RequiredArgsConstructor
public class MasterDataController {

    private final MasterDataService masterDataService;

    @PostMapping("/materials")
    public ApiResponse<String> saveMaterial(@RequestBody MaterialCommand command) {
        return ApiResponse.ok(masterDataService.saveMaterial(command.materialId(), command.name(),
                command.category(), command.unit(), command.referencePrice()));
    }

    @GetMapping("/materials")
    public ApiResponse<List<Material>> materials() {
        return ApiResponse.ok(masterDataService.listMaterials());
    }

    @PostMapping("/customers")
    public ApiResponse<String> saveCustomer(@RequestBody CustomerCommand command) {
        return ApiResponse.ok(masterDataService.saveCustomer(command.customerId(), command.name(),
                command.taxNo(), command.contact()));
    }

    @GetMapping("/customers")
    public ApiResponse<List<Customer>> customers() {
        return ApiResponse.ok(masterDataService.listCustomers());
    }

    @PostMapping("/suppliers")
    public ApiResponse<String> saveSupplier(@RequestBody SupplierCommand command) {
        return ApiResponse.ok(masterDataService.saveSupplier(command.supplierId(), command.name(),
                command.taxNo(), command.contact()));
    }

    @GetMapping("/suppliers")
    public ApiResponse<List<Supplier>> suppliers() {
        return ApiResponse.ok(masterDataService.listSuppliers());
    }

    public record MaterialCommand(String materialId, String name, String category, String unit, String referencePrice) {
    }

    public record CustomerCommand(String customerId, String name, String taxNo, String contact) {
    }

    public record SupplierCommand(String supplierId, String name, String taxNo, String contact) {
    }
}
