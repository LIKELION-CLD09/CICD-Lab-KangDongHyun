package com.proj.part2.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.proj.part2.domain.UserAccount;
import com.proj.part2.repository.AccountRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.*;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties={"spring.datasource.url=jdbc:h2:mem:reservations;MODE=MySQL",
    "spring.datasource.username=sa","spring.datasource.password=","spring.profiles.active=test"})
@AutoConfigureMockMvc
class ReservationApiTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired AccountRepository accounts;
    @Autowired JdbcTemplate db;

    MockHttpSession session(String name, String role) {
        var principal = new AccountPrincipal(accounts.saveAndFlush(new UserAccount(name+"@example.test","unused",name,role)));
        var context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(principal,null,principal.getAuthorities()));
        var session = new MockHttpSession();
        session.setAttribute("SPRING_SECURITY_CONTEXT",context);
        return session;
    }

    ResultActions send(MockHttpSession session, MockHttpServletRequestBuilder request) throws Exception {
        var csrf = mvc.perform(get("/api/auth/csrf").session(session)).andReturn().getResponse();
        String token = json.readTree(csrf.getContentAsByteArray()).get("token").asText();
        return mvc.perform(request.session(session).header("X-CSRF-TOKEN",token).contentType("application/json"));
    }

    @Test void documentsSessionRequests() throws Exception {
        mvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
            .andExpect(jsonPath("$.components.securitySchemes.csrf.name").value("X-CSRF-TOKEN"))
            .andExpect(jsonPath("$.paths['/api/admin/reservations/{id}/approve'].patch").exists());
    }

    @Test void checksOwnershipFiltersAndTransitions() throws Exception {
        var owner = session("owner","USER");
        var other = session("other","USER");
        var admin = session("admin","ADMIN");
        var room = send(admin, post("/api/admin/resources").content("""
            {"name":"Room A","location":"Seoul","type":"MEETING_ROOM","description":"test",
             "meetingRoom":{"capacity":4,"amenities":[]}}
            """)).andExpect(status().isCreated()).andReturn().getResponse();
        long resource = json.readTree(room.getContentAsByteArray()).get("id").asLong();
        send(owner,get("/api/resources").param("minCapacity","4").param("keyword","Seoul")
            .param("type","MEETING_ROOM").param("status","AVAILABLE")).andExpect(jsonPath("$.totalElements").value(1));
        var start = OffsetDateTime.now().plusDays(1).truncatedTo(ChronoUnit.MINUTES);
        for (String action : new String[]{"cancel","reject","complete","no-show"}) {
            start = start.plusHours(2);
            var body = json.writeValueAsBytes(Map.of("resourceId",resource,"purpose","test","startAt",start,"endAt",start.plusHours(1)));
            var result = send(owner,post("/api/reservations").content(body)).andExpect(status().isCreated()).andReturn().getResponse();
            long id = json.readTree(result.getContentAsByteArray()).get("id").asLong();
            String path = "/api/reservations/"+id;
            String management = "/api/admin/reservations/"+id;
            send(other,get(path)).andExpect(status().isForbidden());
            send(other,patch(path+"/cancel")).andExpect(status().isForbidden());
            send(other,get("/api/reservations")).andExpect(jsonPath("$.totalElements").value(0));
            send(owner,get("/api/reservations").param("status","PENDING").param("resourceId",""+resource)
                .param("from",start.toString()).param("to",start.plusMinutes(30).toString()).param("size","1"))
                .andExpect(jsonPath("$.content[0].id").value(id));
            if (action.equals("cancel")) {
                send(owner,patch(path+"/cancel")).andExpect(jsonPath("$.status").value("CANCELED"));
                send(admin,patch(management+"/approve")).andExpect(status().isConflict());
            } else if (action.equals("reject")) {
                send(admin,patch(management+"/reject").content("{\"reason\":\" \"}")).andExpect(status().isBadRequest());
                send(admin,patch(management+"/reject").content("{\"reason\":\"maintenance\"}"))
                    .andExpect(jsonPath("$.rejectionReason").value("maintenance"));
            } else {
                send(admin,patch(management+"/approve")).andExpect(jsonPath("$.status").value("APPROVED"));
                send(admin,patch(management+"/"+action)).andExpect(status().isConflict());
                db.update("update reservations set start_at=?, end_at=? where id=?",start.minusDays(3).toLocalDateTime(),
                    start.minusDays(3).plusHours(1).toLocalDateTime(),id);
                send(owner,patch(path+"/cancel")).andExpect(jsonPath("$.code").value("CANCELLATION_CLOSED"));
                send(admin,patch(management+"/"+action)).andExpect(jsonPath("$.status").value(action.equals("complete")?"COMPLETED":"NO_SHOW"));
            }
        }
        for (String field : new String[]{"from","status"}) {
            send(owner,get("/api/reservations").param(field,"invalid")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        }
        send(owner,get("/api/reservations/999999")).andExpect(status().isNotFound())
            .andExpect(jsonPath("$.code").value("RESERVATION_NOT_FOUND"));
    }
}
