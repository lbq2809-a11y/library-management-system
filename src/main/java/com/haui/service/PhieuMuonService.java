package com.haui.service;

import com.haui.entity.PhieuMuon;
import com.haui.entity.Sach;
import com.haui.entity.User;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.WebApplicationException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

@ApplicationScoped
public class PhieuMuonService {

    public List<PhieuMuon> layTatCaPhieu() {
        return PhieuMuon.listAll();
    }

    public CompletableFuture<List<PhieuMuon>> layTatCaPhieuAsync() {
        return CompletableFuture.supplyAsync(() -> PhieuMuon.listAll());
    }

    // Độc giả đăng ký mượn sách -> Trạng thái ban đầu là CHO_DUYET (Chưa trừ kho sách)
    @Transactional
    public PhieuMuon muonSach(Long userId, Long sachId) {
        User user = User.findById(userId);
        Sach sach = Sach.findById(sachId);

        if (user == null || sach == null) throw new WebApplicationException("Sai thông tin!", 400);
        if (sach.soLuong <= 0) throw new WebApplicationException("Sách đã hết trong kho!", 400);

        PhieuMuon phieu = new PhieuMuon();
        phieu.user = user;
        phieu.sach = sach;
        phieu.ngayMuon = LocalDate.now();
        phieu.ngayHenTra = LocalDate.now().plusDays(14);
        phieu.trangThai = "CHO_DUYET"; // Đổi sang chờ duyệt thay vì cho mượn thẳng
        phieu.tienPhat = 0.0;
        phieu.persist();
        return phieu;
    }

    // Admin bấm phê duyệt -> Trừ kho sách, chính thức chuyển sang DANG_MUON
    @Transactional
    public PhieuMuon duyetChoMuon(Long id) {
        PhieuMuon phieu = PhieuMuon.findById(id);
        if (phieu == null) throw new WebApplicationException("Không tìm thấy phiếu!", 404);
        if (!"CHO_DUYET".equals(phieu.trangThai)) throw new WebApplicationException("Phiếu này không ở trạng thái chờ duyệt!", 400);
        
        if (phieu.sach.soLuong <= 0) throw new WebApplicationException("Sách hiện tại đã bị mượn hết sạch!", 400);
        
        phieu.sach.soLuong--; // Trừ số lượng sách trong kho
        phieu.trangThai = "DANG_MUON";
        phieu.ngayMuon = LocalDate.now(); // Cập nhật lại ngày bắt đầu mượn thực tế từ lúc duyệt
        phieu.ngayHenTra = LocalDate.now().plusDays(14);
        return phieu;
    }

    // Admin bấm từ chối mượn sách
    @Transactional
    public PhieuMuon tuChoiMuon(Long id) {
        PhieuMuon phieu = PhieuMuon.findById(id);
        if (phieu == null) throw new WebApplicationException("Không tìm thấy phiếu!", 404);
        if (!"CHO_DUYET".equals(phieu.trangThai)) throw new WebApplicationException("Không thể từ chối phiếu này!", 400);
        
        phieu.trangThai = "TU_CHOI";
        return phieu;
    }

    @Transactional
    public PhieuMuon traSach(Long id) {
        PhieuMuon phieu = PhieuMuon.findById(id);
        if (phieu == null) throw new WebApplicationException("Không thấy phiếu!", 404);
        if ("DA_TRA".equals(phieu.trangThai)) throw new WebApplicationException("Đã trả rồi!", 400);

        // Chỉ hoàn trả lại kho nếu phiếu đó từng được duyệt đi (DANG_MUON)
        if ("DANG_MUON".equals(phieu.trangThai)) {
            phieu.sach.soLuong++;
        }
        
        phieu.ngayTraThucTe = LocalDate.now();
        phieu.trangThai = "DA_TRA";

        if (phieu.ngayTraThucTe.isAfter(phieu.ngayHenTra)) {
            long tre = ChronoUnit.DAYS.between(phieu.ngayHenTra, phieu.ngayTraThucTe);
            phieu.tienPhat = tre * 5000.0; // Phạt 5.000đ / ngày trễ hạn
        }
        return phieu;
    }

    @Transactional
    public PhieuMuon giaHanSach(Long id) {
        PhieuMuon phieu = PhieuMuon.findById(id);
        if (phieu == null) throw new WebApplicationException("Không thấy phiếu!", 404);
        if (!"DANG_MUON".equals(phieu.trangThai)) throw new WebApplicationException("Không thể gia hạn!", 400);

        phieu.ngayHenTra = phieu.ngayHenTra.plusDays(7);
        return phieu;
    }

    // ================= XỬ LÝ 3 CHỨC NĂNG BỔ SUNG THEO ĐỀ XUẤT =================

    // CHỨC NĂNG 1: Sinh viên tự hủy yêu cầu mượn khi đang ở trạng thái CHO_DUYET
    @Transactional
    public boolean huyPhieuMuonChoDuyet(Long id) {
        PhieuMuon phieu = PhieuMuon.findById(id);
        if (phieu == null) return false;
        
        // Chỉ cho phép xóa/hủy nếu chưa được Admin duyệt đi
        if ("CHO_DUYET".equals(phieu.trangThai)) {
            phieu.delete();
            return true;
        }
        return false;
    }

    // CHỨC NĂNG 2: Tổng hợp số liệu Dashboard Admin (Sử dụng HQL Panache)
    public Map<String, Long> layThongKeThuVien() {
        Map<String, Long> maps = new HashMap<>();
        
        long tongSach = Sach.count();
        long choDuyet = PhieuMuon.count("trangThai = 'CHO_DUYET'");
        long dangMuon = PhieuMuon.count("trangThai = 'DANG_MUON'");
        
        // Quá hạn: trạng thái đang mượn và ngày hẹn trả nhỏ hơn ngày hiện tại
        long quaHan = PhieuMuon.count("trangThai = 'DANG_MUON' AND ngayHenTra < ?1", LocalDate.now());

        maps.put("tongSach", tongSach);
        maps.put("choDuyet", choDuyet);
        maps.put("dangMuon", dangMuon);
        maps.put("quaHan", quaHan);
        return maps;
    }

    // CHỨC NĂNG 3: Lấy danh sách phiếu mượn đã bị trễ hẹn (Quá hạn) để phục vụ cảnh báo báo đỏ
    public List<PhieuMuon> layDanhSachPhieuQuaHan() {
        return PhieuMuon.list("trangThai = 'DANG_MUON' AND ngayHenTra < ?1", LocalDate.now());
    }
}