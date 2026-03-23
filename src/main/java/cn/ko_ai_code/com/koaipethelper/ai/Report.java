package cn.ko_ai_code.com.koaipethelper.ai;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

@Data
public class Report implements Serializable {

    private String questionAnalyse;

    private String riskAssessment;

    private List<String> ProfessionalAdvice;

    private List<String> needToSupply;

    private String importantNotice;
}
