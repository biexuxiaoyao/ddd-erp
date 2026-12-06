package com.example.erp.application.finance;

import com.example.erp.domain.finance.Voucher;
import com.example.erp.domain.finance.VoucherRepository;
import com.example.erp.domain.shared.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** 凭证查询服务（CQRS 查询侧）。 */
@Service
@RequiredArgsConstructor
public class VoucherQueryService {

    private final VoucherRepository voucherRepository;

    @Transactional(readOnly = true)
    public VoucherDTO getVoucher(String voucherNo) {
        Voucher voucher = voucherRepository.find(voucherNo)
                .orElseThrow(() -> new ResourceNotFoundException("凭证不存在: " + voucherNo));
        return VoucherDTO.from(voucher);
    }

    @Transactional(readOnly = true)
    public VoucherDTO findByBizDocNo(String bizDocNo) {
        Voucher voucher = voucherRepository.findByBizDocNo(bizDocNo)
                .orElseThrow(() -> new ResourceNotFoundException("凭证不存在，业务单据: " + bizDocNo));
        return VoucherDTO.from(voucher);
    }
}
