package tn.esprit.autoloc.service;

import java.util.List;

import tn.esprit.autoloc.dto.EmployeDTO;

public interface IEmployeService {
    EmployeDTO create(EmployeDTO employe);

    EmployeDTO findById(Long id);

    List<EmployeDTO> findAll();

    EmployeDTO update(Long id, EmployeDTO employe);

    void deleteById(Long id);
}
