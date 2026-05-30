package com.mistakenote.entity.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 科目显示配置
 */
@Getter
@AllArgsConstructor
public enum SubjectEnum {

    MATH("数学", "📐", "bg-blue-100"),
    PHYSICS("物理", "⚛️", "bg-purple-100"),
    ENGLISH("英语", "🔤", "bg-pink-100"),
    CHEMISTRY("化学", "🧪", "bg-green-100"),
    HISTORY("历史", "📜", "bg-orange-100"),
    GEOGRAPHY("地理", "🗺️", "bg-cyan-100"),
    CHINESE("语文", "📖", "bg-red-100"),
    BIOLOGY("生物", "🧬", "bg-teal-100"),
    POLITICS("政治", "⚖️", "bg-yellow-100"),
    OTHER("其他", "📚", "bg-gray-100"),
    ;
    private final String subject;
    private final String emoji;
    private final String color;

    /**
     * 根据科目名称查询科目配置
     */
    public static SubjectEnum getSubjectConfig(String subject) {
        if (subject == null || subject.isEmpty()) {
            return OTHER;
        }
        SubjectEnum[] subjectEnums = SubjectEnum.values();
        for (SubjectEnum subjectEnum : subjectEnums) {
            if (subject.contains(subjectEnum.getSubject())) {
                return subjectEnum;
            }
        }
        return OTHER;
    }
}
