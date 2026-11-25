package org.denisborovkov.librarymanager2.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.denisborovkov.librarymanager2.dto.loan.CreateLoanRequest;
import org.denisborovkov.librarymanager2.dto.loan.LoanDto;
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

    @PostMapping("/create")
    @ResponseStatus(HttpStatus.CREATED)
    public LoanDto createLoan(@Valid @RequestBody CreateLoanRequest request) {
        return loanService.createLoan(request);
    }

    @GetMapping("/{id}")
    public LoanDto getLoan(@PathVariable UUID id) {
        return loanService.getLoanById(id);
    }

    @GetMapping
    public PagedModel<LoanDto> getLoanPage(Pageable pageable) {
        Page<LoanDto> page = loanService.getLoanPage(pageable);
        return new PagedModel<>(page);
    }

    @PatchMapping("/update")
    public LoanDto updateLoanPeriod(@Valid @RequestBody UpdateLoanPeriodRequest request) {
        return loanService.updateLoanPeriod(request);
    }
}
