package com.haui.resource;

import com.haui.entity.PhieuMuon;
import com.haui.service.PhieuMuonService;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletionStage;

@Path("/api/muon-sach")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class PhieuMuonResource {

    @Inject
    PhieuMuonService phieuMuonService;

    // Sử dụng API không đồng bộ CompletionStage đúng chuẩn kỹ thuật Quarkus Reactive đề bài yêu cầu
    @GET
    @Path("/admin/async")
    public CompletionStage<List<PhieuMuon>> getAllAsync() {
        return phieuMuonService.layTatCaPhieuAsync();
    }

    @GET
    @Path("/admin")
    public List<PhieuMuon> getAll() {
        return phieuMuonService.layTatCaPhieu();
    }

    @POST
    public Response muon(@QueryParam("userId") Long userId, @QueryParam("sachId") Long sachId) {
        PhieuMuon phieu = phieuMuonService.muonSach(userId, sachId);
        return Response.status(Response.Status.CREATED).entity(phieu).build();
    }

    @PUT
    @Path("/tra/{id}")
    public PhieuMuon tra(@PathParam("id") Long id) {
        return phieuMuonService.traSach(id);
    }

    @PUT
    @Path("/gia-han/{id}")
    public PhieuMuon giaHan(@PathParam("id") Long id) {
        return phieuMuonService.giaHanSach(id);
    }

    // ================= CHỨC NĂNG 1: ĐỘC GIẢ TỰ HỦY YÊU CẦU MƯỢN SÁCH =================
    @DELETE
    @Path("/huy/{id}")
    public Response huyYeuCau(@PathParam("id") Long id) {
        try {
            boolean thanhCong = phieuMuonService.huyPhieuMuonChoDuyet(id);
            if (thanhCong) {
                return Response.ok("{\"message\":\"Hủy yêu cầu thành công\"}").build();
            } else {
                return Response.status(Response.Status.BAD_REQUEST)
                        .entity("{\"message\":\"Không thể hủy phiếu đã được phê duyệt hoặc xử lý\"}")
                        .build();
            }
        } catch (Exception e) {
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity("{\"message\":\"Lỗi server: " + e.getMessage() + "\"}")
                    .build();
        }
    }

    // ================= CHỨC NĂNG 2: THỐNG KÊ DASHBOARD CHO ADMIN =================
    @GET
    @Path("/admin/thong-ke")
    public Response getThongKeAdmin() {
        try {
            Map<String, Long> thongKeData = phieuMuonService.layThongKeThuVien();
            return Response.ok(thongKeData).build();
        } catch (Exception e) {
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity("{\"message\":\"Lỗi hệ thống thống kê: " + e.getMessage() + "\"}")
                    .build();
        }
    }

    // ================= CHỨC NĂNG 3: KIỂM TRA PHIẾU QUÁ HẠN (ỨNG DỤNG BÁO ĐỎ FRONT-END) =================
    @GET
    @Path("/admin/qua-han")
    public List<PhieuMuon> getPhieuQuaHan() {
        return phieuMuonService.layDanhSachPhieuQuaHan();
    }
}