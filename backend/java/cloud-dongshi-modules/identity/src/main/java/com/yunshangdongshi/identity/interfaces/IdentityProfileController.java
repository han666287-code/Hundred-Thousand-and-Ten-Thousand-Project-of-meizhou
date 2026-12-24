package com.yunshangdongshi.identity.interfaces;

import com.yunshangdongshi.common.api.ApiResponse;
import com.yunshangdongshi.common.request.RequestContext;
import com.yunshangdongshi.identity.application.IdentityProfileService;
import com.yunshangdongshi.identity.domain.IdentityUser;
import com.yunshangdongshi.identity.domain.UserAddress;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/users/me")
public class IdentityProfileController {
    private final IdentityProfileService service;

    public IdentityProfileController(IdentityProfileService service) {
        this.service = service;
    }

    @GetMapping
    public ApiResponse<UserView> me(Authentication authentication) {
        IdentityUser user = service.currentUser(userId(authentication));
        return ApiResponse.success(new UserView(
                user.getId(), user.getUserNo(), user.getNickname(), user.getStatus()
        ), RequestContext.currentRequestId());
    }

    @PatchMapping
    public ApiResponse<Void> updateNickname(
            Authentication authentication,
            @Valid @RequestBody NicknameRequest request
    ) {
        service.updateNickname(userId(authentication), request.nickname());
        return ApiResponse.success(null, RequestContext.currentRequestId());
    }

    @PostMapping("/mobile/bind")
    public ApiResponse<Void> bindMobile(
            Authentication authentication,
            @Valid @RequestBody PhoneVerificationRequest request
    ) {
        service.bindVerifiedPhone(userId(authentication), request.verificationToken());
        return ApiResponse.success(null, RequestContext.currentRequestId());
    }

    @GetMapping("/addresses")
    public ApiResponse<List<AddressView>> addresses(Authentication authentication) {
        return ApiResponse.success(
                service.addresses(userId(authentication)).stream().map(this::toView).toList(),
                RequestContext.currentRequestId()
        );
    }

    @PostMapping("/addresses")
    public ApiResponse<AddressView> createAddress(
            Authentication authentication,
            @Valid @RequestBody AddressRequest request
    ) {
        UserAddress address = service.createAddress(
                userId(authentication),
                new IdentityProfileService.AddressCommand(
                        request.receiverName(), request.mobile(), request.province(),
                        request.city(), request.district(), request.detailAddress(),
                        request.defaultAddress()
                )
        );
        return ApiResponse.success(toView(address), RequestContext.currentRequestId());
    }

    @DeleteMapping("/addresses/{addressId}")
    public ApiResponse<Void> deleteAddress(
            Authentication authentication,
            @PathVariable long addressId
    ) {
        service.deleteAddress(userId(authentication), addressId);
        return ApiResponse.success(null, RequestContext.currentRequestId());
    }

    @PostMapping("/teacher/activate")
    public ApiResponse<Void> activateTeacher(
            Authentication authentication,
            @Valid @RequestBody TeacherActivationRequest request
    ) {
        service.activateTeacher(userId(authentication), request.realName());
        return ApiResponse.success(null, RequestContext.currentRequestId());
    }

    @PostMapping("/closure")
    public ApiResponse<Void> closeAccount(Authentication authentication) {
        service.closeOrdinaryAccount(userId(authentication));
        return ApiResponse.success(null, RequestContext.currentRequestId());
    }

    private long userId(Authentication authentication) {
        return Long.parseLong(authentication.getName());
    }

    private AddressView toView(UserAddress address) {
        return new AddressView(
                address.getId(), address.getUserId(), address.getReceiverName(),
                address.getReceiverMobileLast4(), address.getProvince(), address.getCity(),
                address.getDistrict(), address.getDetailAddress(), address.isDefaultAddress()
        );
    }

    public record UserView(Long id, String userNo, String nickname, String status) {
    }

    public record NicknameRequest(@NotBlank String nickname) {
    }

    public record PhoneVerificationRequest(@NotBlank String verificationToken) {
    }

    public record AddressRequest(
            @NotBlank String receiverName,
            @NotBlank String mobile,
            @NotBlank String province,
            @NotBlank String city,
            @NotBlank String district,
            @NotBlank String detailAddress,
            boolean defaultAddress
    ) {
    }

    public record AddressView(
            Long id,
            Long userId,
            String receiverName,
            String mobileLast4,
            String province,
            String city,
            String district,
            String detailAddress,
            boolean defaultAddress
    ) {
    }

    public record TeacherActivationRequest(@NotBlank String realName) {
    }
}
