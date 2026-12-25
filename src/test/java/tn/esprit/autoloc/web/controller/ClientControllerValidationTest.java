package tn.esprit.autoloc.web.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import tn.esprit.autoloc.dto.ClientDTO;
import tn.esprit.autoloc.exception.ResourceNotFoundException;
import tn.esprit.autoloc.service.IClientService;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ClientControllerValidationTest {

    private IClientService service;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        service = mock(IClientService.class);
        mvc = MockMvcBuilders.standaloneSetup(new ClientController(service))
                .setControllerAdvice(new ApiExceptionHandler())
                .build();
    }

    @Test
    void invalidDTOProducesStructured400() throws Exception {
        mvc.perform(post("/clients")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nom\":\"\",\"prenom\":\"Ahmed\",\"email\":\"incorrect\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.statut").value(400))
                .andExpect(jsonPath("$.erreurs.nom").exists())
                .andExpect(jsonPath("$.erreurs.email").exists());
        verifyNoInteractions(service);
    }

    @Test
    void malformedJsonProduces400() throws Exception {
        mvc.perform(post("/clients").contentType(MediaType.APPLICATION_JSON).content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.statut").value(400));
        verifyNoInteractions(service);
    }

    @Test
    void notFoundProducesStructured404() throws Exception {
        when(service.findById(404L)).thenThrow(new ResourceNotFoundException("Client", 404L));
        mvc.perform(get("/clients/404"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.statut").value(404))
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void successfulCreationReturnsDTO() throws Exception {
        ClientDTO saved = new ClientDTO();
        saved.setIdClient(1L);
        saved.setNom("Ben Salah");
        saved.setPrenom("Ahmed");
        saved.setEmail("ahmed@example.com");
        when(service.create(any(ClientDTO.class))).thenReturn(saved);

        mvc.perform(post("/clients")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nom\":\"Ben Salah\",\"prenom\":\"Ahmed\",\"email\":\"ahmed@example.com\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idClient").value(1))
                .andExpect(jsonPath("$.reservations").doesNotExist());
    }
}
