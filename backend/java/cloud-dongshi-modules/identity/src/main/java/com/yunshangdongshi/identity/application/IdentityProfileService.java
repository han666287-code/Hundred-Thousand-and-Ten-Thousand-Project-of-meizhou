package com.yunshangdongshi.identity.application;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.identity.domain.IdentityUser;
import com.yunshangdongshi.identity.domain.TeacherProfile;
import com.yunshangdongshi.identity.domain.UserAddress;
import com.yunshangdongshi.identity.persistence.IdentityUserMapper;
import com.yunshangdongshi.identity.persistence.TeacherImportMapper;
import com.yunshangdongshi.identity.persistence.UserAddressMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.regex.Pattern;

@Service
public class IdentityProfileService {
    private static final Pattern MOBILE = Pattern.compile("^1[3-9]\\d{9}$");

    private final IdentityUserMapper userMapper;
    private final UserAddressMapper addressMapper;
    private final TeacherImportMapper teacherMapper;
    private final PhoneVerificationGateway phoneVerification;
    private final PhoneCryptoService phoneCrypto;

    public IdentityProfileService(
            IdentityUserMapper userMapper,
            UserAddressMapper addressMapper,
            TeacherImportMapper teacherMapper,
            PhoneVerificationGateway phoneVerification,
            PhoneCryptoService phoneCrypto
    ) {
        this.userMapper = userMapper;
        this.addressMapper = addressMapper;
        this.teacherMapper = teacherMapper;
        this.phoneVerification = phoneVerification;
        this.phoneCrypto = phoneCrypto;
    }

    public IdentityUser currentUser(long userId) {
        IdentityUser user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        return user;
    }

    public void updateNickname(long userId, String nickname) {
        IdentityUser user = currentUser(userId);
        user.setNickname(nickname);
        userMapper.updateById(user);
    }

    @Transactional
    public void bindVerifiedPhone(long userId, String verificationToken) {
        String phone = phoneVerification.verifyAndGetPhone(verificationToken);
        if (phone == null || !MOBILE.matcher(phone).matches()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "手机号格式不正确");
        }
        String phoneHash = phoneCrypto.hash(phone);
        Long duplicates = userMapper.selectCount(
                Wrappers.<IdentityUser>lambdaQuery()
                        .eq(IdentityUser::getMobileHash, phoneHash)
                        .ne(IdentityUser::getId, userId)
        );
        if (duplicates > 0) {
            throw new BusinessException(ErrorCode.CONFLICT, "手机号已绑定其他账号");
        }
        IdentityUser user = currentUser(userId);
        user.setMobileEncrypted(phoneCrypto.encrypt(phone));
        user.setMobileHash(phoneHash);
        user.setMobileLast4(phone.substring(phone.length() - 4));
        userMapper.updateById(user);
    }

    public List<UserAddress> addresses(long userId) {
        return addressMapper.selectList(
                Wrappers.<UserAddress>lambdaQuery()
                        .eq(UserAddress::getUserId, userId)
                        .eq(UserAddress::getStatus, "ACTIVE")
                        .orderByDesc(UserAddress::getId)
        );
    }

    public AddressSnapshot addressSnapshot(long userId, long addressId) {
        UserAddress address = addressMapper.selectById(addressId);
        if (address == null || address.getUserId() == null
                || address.getUserId() != userId
                || !"ACTIVE".equals(address.getStatus())) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        return new AddressSnapshot(
                address.getId(),
                address.getReceiverName(),
                phoneCrypto.decrypt(address.getReceiverMobileEncrypted()),
                address.getProvince(),
                address.getCity(),
                address.getDistrict(),
                address.getDetailAddress()
        );
    }

    @Transactional
    public UserAddress createAddress(long userId, AddressCommand command) {
        if (!MOBILE.matcher(command.mobile()).matches()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "收货手机号格式不正确");
        }
        if (command.defaultAddress()) {
            UserAddress clear = new UserAddress();
            clear.setDefaultAddress(false);
            addressMapper.update(
                    clear,
                    Wrappers.<UserAddress>lambdaUpdate()
                            .eq(UserAddress::getUserId, userId)
                            .eq(UserAddress::getStatus, "ACTIVE")
            );
        }
        UserAddress address = new UserAddress();
        address.setUserId(userId);
        address.setReceiverName(command.receiverName());
        address.setReceiverMobileEncrypted(phoneCrypto.encrypt(command.mobile()));
        address.setReceiverMobileHash(phoneCrypto.hash(command.mobile()));
        address.setReceiverMobileLast4(command.mobile().substring(7));
        address.setProvince(command.province());
        address.setCity(command.city());
        address.setDistrict(command.district());
        address.setDetailAddress(command.detailAddress());
        address.setDefaultAddress(command.defaultAddress());
        address.setStatus("ACTIVE");
        addressMapper.insert(address);
        return address;
    }

    @Transactional
    public void deleteAddress(long userId, long addressId) {
        UserAddress address = addressMapper.selectById(addressId);
        if (address == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        if (address.getUserId() != userId) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
        UserAddress update = new UserAddress();
        update.setStatus("DISABLED");
        addressMapper.update(
                update,
                Wrappers.<UserAddress>lambdaUpdate().eq(UserAddress::getId, addressId)
        );
    }

    @Transactional
    public void activateTeacher(long userId, String realName) {
        IdentityUser user = currentUser(userId);
        if (user.getMobileHash() == null) {
            throw new BusinessException(ErrorCode.CONFLICT, "请先绑定手机号");
        }
        List<TeacherProfile> matches = teacherMapper.selectPendingByMobile(user.getMobileHash());
        if (matches.size() != 1) {
            throw new BusinessException(ErrorCode.CONFLICT, "教师身份匹配冲突，请转人工处理");
        }
        TeacherProfile teacher = matches.get(0);
        if (realName == null || !realName.equals(teacher.getPrebuiltName())) {
            throw new BusinessException(ErrorCode.CONFLICT, "姓名核验不一致");
        }
        if (teacherMapper.activate(teacher.getId(), userId) != 1) {
            throw new BusinessException(ErrorCode.CONFLICT, "教师身份已被激活");
        }
    }

    @Transactional
    public void closeOrdinaryAccount(long userId) {
        if (teacherMapper.countByUser(userId) > 0) {
            throw new BusinessException(ErrorCode.CONFLICT, "教师账号需学校人工处理");
        }
        IdentityUser user = currentUser(userId);
        user.setStatus("CLOSED");
        userMapper.updateById(user);
    }

    public record AddressCommand(
            String receiverName,
            String mobile,
            String province,
            String city,
            String district,
            String detailAddress,
            boolean defaultAddress
    ) {
    }

    public record AddressSnapshot(
            Long id,
            String receiverName,
            String receiverMobile,
            String province,
            String city,
            String district,
            String detailAddress
    ) {
    }
}
