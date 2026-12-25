package com.yunshangdongshi.identity.application;

import com.yunshangdongshi.common.error.BusinessException;
import com.yunshangdongshi.common.error.ErrorCode;
import com.yunshangdongshi.identity.domain.TeacherIdentityRecord;
import com.yunshangdongshi.identity.persistence.TeacherImportMapper;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class TeacherDirectoryService {
    private final TeacherImportMapper mapper;

    public TeacherDirectoryService(TeacherImportMapper mapper) {
        this.mapper = mapper;
    }

    public TeacherIdentityRecord requireById(long teacherId) {
        TeacherIdentityRecord teacher = mapper.selectIdentityById(teacherId);
        if (teacher == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        return teacher;
    }

    public TeacherIdentityRecord requireActiveByUser(long userId) {
        List<TeacherIdentityRecord> teachers =
                mapper.selectActiveIdentitiesByUser(userId);
        if (teachers.isEmpty()) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        if (teachers.size() > 1) {
            throw new BusinessException(
                    ErrorCode.CONFLICT, "当前用户关联多个教师身份，请转人工处理"
            );
        }
        return teachers.get(0);
    }
}
