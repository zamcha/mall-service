package vn.tqd.mobilemall.mallservice.utils;

import lombok.*;
import lombok.experimental.SuperBuilder;

@Data
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
public class UserCurrent {
    private String userID;
    private String email;
}
