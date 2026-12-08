package org.denisborovkov.librarymanager2.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.denisborovkov.librarymanager2.dto.loan.CreateLoanRequest;
import org.denisborovkov.librarymanager2.dto.loan.LoanDTO;
import org.denisborovkov.librarymanager2.dto.loan.UpdateLoanPeriodRequest;
import org.denisborovkov.librarymanager2.service.LoanService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/loans")
@RequiredArgsConstructor
@Validated
public class LoanController {

    private final LoanService loanService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public LoanDTO createLoan(@Valid @RequestBody CreateLoanRequest request) {
        return loanService.createLoan(request);
    }

    @PostMapping("/{id}")
    public LoanDTO returnLoan(@PathVariable UUID id) {
        return loanService.returnLoan(id);
    }

    @GetMapping("/{id}")
    public LoanDTO getLoan(@PathVariable UUID id) {
        return loanService.getLoanById(id);
    }

    @GetMapping
    public PagedModel<LoanDTO> getLoanPage(Pageable pageable) {
        Page<LoanDTO> page = loanService.getLoanPage(pageable);
        return new PagedModel<>(page);
    }

    @PatchMapping
    public LoanDTO updateLoanPeriod(@Valid @RequestBody UpdateLoanPeriodRequest request) {
        return loanService.updateLoanPeriod(request);
    }
}
