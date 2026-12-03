package vn.rikkei.helpdesk;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import vn.rikkei.helpdesk.ticket.Ticket;
import vn.rikkei.helpdesk.ticket.TicketRepository;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class TicketApiTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private TicketRepository ticketRepository;

    @Test
    void danhSachTicketSapXepMoiNhatTruoc() throws Exception {
        LocalDateTime cungThoiDiem = LocalDateTime.now().plusHours(1).withNano(0);
        Ticket t1 = taoTicket("Moi 1", "LOW", "OPEN", cungThoiDiem);
        Ticket t2 = taoTicket("Moi 2", "LOW", "OPEN", cungThoiDiem);

        mvc.perform(get("/api/tickets"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(t2.getId()))
                .andExpect(jsonPath("$.content[1].id").value(t1.getId()))
                .andExpect(jsonPath("$.content[2].id").value(4))
                .andExpect(jsonPath("$.content[3].id").value(2))
                .andExpect(jsonPath("$.content[4].id").value(1))
                .andExpect(jsonPath("$.content[5].id").value(3));
    }

    @Test
    void chuyenTrangThaiVaCapNhatResolvedAt() throws Exception {
        mvc.perform(patch("/api/tickets/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"CLOSED\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("INVALID_TRANSITION"));

        mvc.perform(patch("/api/tickets/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"IN_PROGRESS\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.resolvedAt").value(nullValue()));

        mvc.perform(patch("/api/tickets/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"RESOLVED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RESOLVED"))
                .andExpect(jsonPath("$.resolvedAt").value(notNullValue()));

        mvc.perform(patch("/api/tickets/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"IN_PROGRESS\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.resolvedAt").value(nullValue()));
    }

    @Test
    void phanCongTicketThanhCong() throws Exception {
        mvc.perform(post("/api/tickets/1/assign")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"assignee\":\"CS5@HelpDesk.VN\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.assignee").value("cs5@helpdesk.vn"));

        mvc.perform(post("/api/tickets/2/assign")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"assignee\":\"cs6@helpdesk.vn\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(2))
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.assignee").value("cs6@helpdesk.vn"));
    }

    @Test
    void phanCongTicketLoi() throws Exception {
        mvc.perform(post("/api/tickets/1/assign")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"assignee\":\"khong-hop-le\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.details[0].field").value("assignee"));

        mvc.perform(post("/api/tickets/9999/assign")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"assignee\":\"cs5@helpdesk.vn\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("NOT_FOUND"));

        mvc.perform(post("/api/tickets/3/assign")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"assignee\":\"cs5@helpdesk.vn\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("INVALID_STATE"));

        mvc.perform(patch("/api/tickets/3/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"CLOSED\"}"))
                .andExpect(status().isOk());

        mvc.perform(post("/api/tickets/3/assign")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"assignee\":\"cs5@helpdesk.vn\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("INVALID_STATE"));
    }

    @Test
    void theoDoiTreSla() throws Exception {
        LocalDateTime muoiGioTruoc = LocalDateTime.now().minusHours(10).withNano(0);
        Ticket t1 = taoTicket("Tre bang 1", "URGENT", "OPEN", muoiGioTruoc);
        Ticket t2 = taoTicket("Tre bang 2", "URGENT", "IN_PROGRESS", muoiGioTruoc);

        mvc.perform(get("/api/tickets/sla-breaches"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(4)))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].subject").value("Không đăng nhập được"))
                .andExpect(jsonPath("$[0].priority").value("HIGH"))
                .andExpect(jsonPath("$[0].status").value("OPEN"))
                .andExpect(jsonPath("$[0].createdAt").value(notNullValue()))
                .andExpect(jsonPath("$[0].hoursOpen").isNumber())
                .andExpect(jsonPath("$[0].slaHours").value(24))
                .andExpect(jsonPath("$[1].id").value(t1.getId()))
                .andExpect(jsonPath("$[1].slaHours").value(4))
                .andExpect(jsonPath("$[2].id").value(t2.getId()))
                .andExpect(jsonPath("$[3].id").value(2));
    }

    @Test
    void thongKeTicket() throws Exception {
        mvc.perform(get("/api/tickets/stats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(4))
                .andExpect(jsonPath("$.byStatus.OPEN").value(2))
                .andExpect(jsonPath("$.byStatus.IN_PROGRESS").value(1))
                .andExpect(jsonPath("$.byStatus.RESOLVED").value(1))
                .andExpect(jsonPath("$.byStatus.CLOSED").value(0))
                .andExpect(jsonPath("$.byPriority.LOW").value(1))
                .andExpect(jsonPath("$.byPriority.MEDIUM").value(1))
                .andExpect(jsonPath("$.byPriority.HIGH").value(1))
                .andExpect(jsonPath("$.byPriority.URGENT").value(1));
    }

    private Ticket taoTicket(String subject, String priority, String status, LocalDateTime createdAt) {
        Ticket t = new Ticket();
        t.setCustomerEmail("test@example.com");
        t.setSubject(subject);
        t.setBody("Noi dung test");
        t.setPriority(priority);
        t.setStatus(status);
        t.setCreatedAt(createdAt);
        return ticketRepository.saveAndFlush(t);
    }
}
