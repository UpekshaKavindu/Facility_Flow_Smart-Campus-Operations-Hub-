package com.web.facilityflow.dto;

import com.web.facilityflow.model.Role;
import lombok.Data;
import java.util.List;

@Data
public class UserDTO {
    private String id;
    private String email;
    private String name;
    private Role roles;
}