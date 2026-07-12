package kr.church.parking;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import org.springframework.mock.web.MockHttpSession;

@SpringBootTest
@AutoConfigureMockMvc
class ParkingControllerTest {
    @Autowired MockMvc mvc;

    @Test void returnsParkingLots() throws Exception {
        mvc.perform(get("/api/parking-lots")).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(4));
    }

    @Test void updatesOccupancy() throws Exception {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(AuthController.ADMIN_SESSION, true);
        mvc.perform(patch("/api/parking-lots/1").session(session).contentType(MediaType.APPLICATION_JSON).content("{\"occupied\":40}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.occupied").value(40)).andExpect(jsonPath("$.available").value(40));
    }

    @Test void rejectsAnonymousUpdate() throws Exception {
        mvc.perform(patch("/api/parking-lots/1").contentType(MediaType.APPLICATION_JSON).content("{\"occupied\":40}"))
                .andExpect(status().isUnauthorized());
    }
}
