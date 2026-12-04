/**
 * Bộ giải thuật y khoa & đánh giá sinh hiệu trực quan theo khuyến cáo chính thống:
 * 1. Phân độ Tăng Huyết Áp theo Hội Tim Mạch Học Quốc Gia Việt Nam (VNHA) & Hội Tim Mạch Châu Âu (ESC).
 * 2. Phân loại Thể Trạng BMI theo chuẩn WHO Khu Vực Tây Thái Bình Dương / Châu Á (IDI & WPRO cho người Việt Nam).
 * 3. Đánh giá ngưỡng SpO2 & Tần số tim (Heart Rate).
 */

export interface BloodPressureEvaluation {
  stage: 'OPTIMAL' | 'NORMAL' | 'HIGH_NORMAL' | 'GRADE_1' | 'GRADE_2' | 'CRISIS' | 'ISOLATED_SYSTOLIC' | 'UNKNOWN';
  label: string;
  badgeText: string;
  severity: 'optimal' | 'normal' | 'warning' | 'orange' | 'danger' | 'critical' | 'neutral';
  bgClass: string;
  borderClass: string;
  textClass: string;
  badgeBgClass: string;
  badgeTextClass: string;
  advice: string;
  isCrisis: boolean;
  matchedRule: string;
  sourceCitation: string;
}

export interface BmiEvaluation {
  bmi: number;
  stage: 'UNDERWEIGHT' | 'NORMAL' | 'PRE_OBESE' | 'OBESE_1' | 'OBESE_2' | 'UNKNOWN';
  label: string;
  badgeText: string;
  severity: 'underweight' | 'normal' | 'warning' | 'orange' | 'danger' | 'neutral';
  bgClass: string;
  borderClass: string;
  textClass: string;
  badgeBgClass: string;
  badgeTextClass: string;
  advice: string;
  matchedRule: string;
  sourceCitation: string;
}

export interface SpO2Evaluation {
  label: string;
  badgeText: string;
  severity: 'normal' | 'warning' | 'danger';
  colorClass: string;
  badgeClass: string;
  matchedRule: string;
  sourceCitation: string;
}

export interface HeartRateEvaluation {
  label: string;
  badgeText: string;
  severity: 'bradycardia' | 'normal' | 'tachycardia';
  colorClass: string;
  badgeClass: string;
  matchedRule: string;
  sourceCitation: string;
}

const BP_SOURCE = 'VNHA 2022 & ESC/ESH';
const BMI_SOURCE = 'WHO WPRO (2000) & QĐ 2892/QĐ-BYT (2022)';
const SPO2_SOURCE = 'BTS Oxygen Guideline (2017) & RCP NEWS2 Scale 1';
const HR_SOURCE = 'AHA & ESC Clinical Guidelines';
const NEWS2_SOURCE = 'Royal College of Physicians (RCP London, 12/2017)';
const NEWS2_SCOPE_NOTE =
  'Phạm vi phòng khám ngoại trú: chấm 5 sinh hiệu (Nhịp thở, SpO2 Scale 1, HA tâm thu, Mạch, Thân nhiệt; tối đa 15đ thực tế trên tổng thang 20đ). Phiên bản nội trú đầy đủ của RCP cộng thêm Oxy hỗ trợ (+2đ) và Tri giác ACVPU (+3đ); bệnh nhân COPD tăng CO2 mạn dùng SpO2 Scale 2 (mục tiêu 88–92%).';

/**
 * Phân độ Huyết Áp theo Khuyến cáo Hội Tim Mạch Quốc Gia Việt Nam (VNHA) & ESC
 * Lấy mức phân độ cao hơn giữa huyết áp tâm thu (SBP) và tâm trương (DBP).
 */
export function evaluateBloodPressure(
  systolicStr: string | number | undefined,
  diastolicStr: string | number | undefined
): BloodPressureEvaluation {
  const sbp = Number(systolicStr);
  const dbp = Number(diastolicStr);

  if (!sbp || !dbp || isNaN(sbp) || isNaN(dbp)) {
    return {
      stage: 'UNKNOWN',
      label: 'Chưa đủ dữ liệu HA',
      badgeText: 'Chưa đo HA',
      severity: 'neutral',
      bgClass: 'bg-slate-50',
      borderClass: 'border-slate-200',
      textClass: 'text-slate-600',
      badgeBgClass: 'bg-slate-100',
      badgeTextClass: 'text-slate-600',
      advice: 'Cần đo cả huyết áp tâm thu và tâm trương.',
      isCrisis: false,
      matchedRule: 'Chưa nhập đủ HA tâm thu (SBP) & tâm trương (DBP)',
      sourceCitation: BP_SOURCE,
    };
  }

  // 1. Cơn Tăng Huyết Áp Khẩn Cấp (Hypertensive Crisis / Emergency)
  if (sbp >= 180 || dbp >= 110) {
    return {
      stage: 'CRISIS',
      label: 'Cơn Tăng Huyết Áp Khẩn Cấp (Hypertensive Crisis)',
      badgeText: '⚠️ Cơn THA Khẩn Cấp',
      severity: 'critical',
      bgClass: 'bg-rose-50/90',
      borderClass: 'border-rose-400',
      textClass: 'text-rose-900',
      badgeBgClass: 'bg-rose-600 animate-pulse',
      badgeTextClass: 'text-white',
      advice: 'Nguy cơ tai biến mạch máu não / biến cố tim mạch cấp. Cần hạ áp và theo dõi sát lâm sàng.',
      isCrisis: true,
      matchedRule: 'SBP ≥ 180 hoặc DBP ≥ 110 mmHg',
      sourceCitation: BP_SOURCE,
    };
  }

  // 2. Tăng Huyết Áp Tâm Thu Đơn Độc (Isolated Systolic Hypertension)
  if (sbp >= 140 && dbp < 90) {
    return {
      stage: 'ISOLATED_SYSTOLIC',
      label: 'Tăng Huyết Áp Tâm Thu Đơn Độc',
      badgeText: 'THA Tâm Thu Đơn Độc',
      severity: 'orange',
      bgClass: 'bg-amber-50/80',
      borderClass: 'border-amber-300',
      textClass: 'text-amber-900',
      badgeBgClass: 'bg-amber-500',
      badgeTextClass: 'text-white',
      advice: 'Hay gặp ở người cao tuổi do xơ cứng động mạch. Cần điều trị kiểm soát tâm thu cẩn trọng.',
      isCrisis: false,
      matchedRule: 'SBP ≥ 140 và DBP < 90 mmHg',
      sourceCitation: BP_SOURCE,
    };
  }

  // 3. Tăng Huyết Áp Độ 2 (Grade 2)
  if (sbp >= 160 || dbp >= 100) {
    return {
      stage: 'GRADE_2',
      label: 'Tăng Huyết Áp Độ 2 (VNHA/ESC)',
      badgeText: 'THA Độ 2',
      severity: 'danger',
      bgClass: 'bg-rose-50/70',
      borderClass: 'border-rose-300',
      textClass: 'text-rose-900',
      badgeBgClass: 'bg-rose-500',
      badgeTextClass: 'text-white',
      advice: 'Cần phối hợp thuốc hạ áp và điều chỉnh lối sống, theo dõi sát đáp ứng điều trị.',
      isCrisis: false,
      matchedRule: 'SBP 160–179 hoặc DBP 100–109 mmHg',
      sourceCitation: BP_SOURCE,
    };
  }

  // 4. Tăng Huyết Áp Độ 1 (Grade 1)
  if (sbp >= 140 || dbp >= 90) {
    return {
      stage: 'GRADE_1',
      label: 'Tăng Huyết Áp Độ 1 (VNHA/ESC)',
      badgeText: 'THA Độ 1',
      severity: 'orange',
      bgClass: 'bg-orange-50/70',
      borderClass: 'border-orange-300',
      textClass: 'text-orange-900',
      badgeBgClass: 'bg-orange-500',
      badgeTextClass: 'text-white',
      advice: 'Khởi đầu thay đổi lối sống hoặc dùng đơn trị liệu thuốc hạ áp theo chỉ định.',
      isCrisis: false,
      matchedRule: 'SBP 140–159 hoặc DBP 90–99 mmHg',
      sourceCitation: BP_SOURCE,
    };
  }

  // 5. Tiền Tăng Huyết Áp / Huyết Áp Bình Thường Cao (High-normal)
  if ((sbp >= 130 && sbp <= 139) || (dbp >= 85 && dbp <= 89)) {
    return {
      stage: 'HIGH_NORMAL',
      label: 'Tiền Tăng Huyết Áp (Bình thường cao)',
      badgeText: 'Tiền THA',
      severity: 'warning',
      bgClass: 'bg-amber-50/60',
      borderClass: 'border-amber-200',
      textClass: 'text-amber-800',
      badgeBgClass: 'bg-amber-100 border border-amber-300',
      badgeTextClass: 'text-amber-900',
      advice: 'Nguy cơ tiến triển thành THA. Cần giảm ăn mặn, giảm cân và tăng vận động.',
      isCrisis: false,
      matchedRule: 'SBP 130–139 hoặc DBP 85–89 mmHg',
      sourceCitation: BP_SOURCE,
    };
  }

  // 6. Huyết Áp Bình Thường (Normal)
  if ((sbp >= 120 && sbp <= 129) || (dbp >= 80 && dbp <= 84)) {
    return {
      stage: 'NORMAL',
      label: 'Huyết Áp Bình Thường (Normal)',
      badgeText: 'HA Bình Thường',
      severity: 'normal',
      bgClass: 'bg-emerald-50/50',
      borderClass: 'border-emerald-200',
      textClass: 'text-emerald-800',
      badgeBgClass: 'bg-emerald-100 border border-emerald-300',
      badgeTextClass: 'text-emerald-800',
      advice: 'Huyết áp trong giới hạn bình thường. Tiếp tục duy trì chế độ sinh hoạt lành mạnh.',
      isCrisis: false,
      matchedRule: 'SBP 120–129 hoặc DBP 80–84 mmHg',
      sourceCitation: BP_SOURCE,
    };
  }

  // 7. Huyết Áp Tối Ưu (Optimal)
  return {
    stage: 'OPTIMAL',
    label: 'Huyết Áp Tối Ưu (Optimal)',
    badgeText: 'HA Tối Ưu',
    severity: 'optimal',
    bgClass: 'bg-teal-50/50',
    borderClass: 'border-teal-200',
    textClass: 'text-teal-900',
    badgeBgClass: 'bg-teal-100 border border-teal-300',
    badgeTextClass: 'text-teal-800',
    advice: 'Chỉ số huyết áp rất tốt và lý tưởng cho hệ tim mạch.',
    isCrisis: false,
    matchedRule: 'SBP < 120 và DBP < 80 mmHg',
    sourceCitation: BP_SOURCE,
  };
}

/**
 * Phân loại Thể Trạng & BMI theo chuẩn WHO Khu Vực Tây Thái Bình Dương / Châu Á (IDI & WPRO)
 * Dành riêng cho người trưởng thành Việt Nam.
 */
export function evaluateBmiAsia(
  weightStr: string | number | undefined,
  heightStr: string | number | undefined,
  precalculatedBmi?: number
): BmiEvaluation {
  let bmi = precalculatedBmi || 0;

  if (!bmi) {
    const w = Number(weightStr);
    const h = Number(heightStr);
    if (w > 0 && h > 0) {
      const heightInMeters = h > 3 ? h / 100 : h;
      bmi = Number((w / (heightInMeters * heightInMeters)).toFixed(1));
    }
  }

  if (!bmi || isNaN(bmi) || bmi <= 0) {
    return {
      bmi: 0,
      stage: 'UNKNOWN',
      label: 'Chưa đủ dữ liệu chiều cao / cân nặng',
      badgeText: 'Chưa tính BMI',
      severity: 'neutral',
      bgClass: 'bg-slate-50',
      borderClass: 'border-slate-200',
      textClass: 'text-slate-600',
      badgeBgClass: 'bg-slate-100',
      badgeTextClass: 'text-slate-600',
      advice: 'Cần nhập chiều cao (cm) và cân nặng (kg).',
      matchedRule: 'Chưa nhập chiều cao & cân nặng',
      sourceCitation: BMI_SOURCE,
    };
  }

  // 1. Gầy / Thiếu cân (< 18.5)
  if (bmi < 18.5) {
    return {
      bmi,
      stage: 'UNDERWEIGHT',
      label: 'Thể Trạng Gầy / Thiếu Cân (WHO Châu Á)',
      badgeText: 'Thiếu Cân (Gầy)',
      severity: 'underweight',
      bgClass: 'bg-sky-50/70',
      borderClass: 'border-sky-200',
      textClass: 'text-sky-900',
      badgeBgClass: 'bg-sky-100 border border-sky-300',
      badgeTextClass: 'text-sky-800',
      advice: 'Cần tăng cường dinh dưỡng, bổ sung năng lượng và đạm để nâng cao thể trạng miễn dịch.',
      matchedRule: 'BMI < 18.5 kg/m²',
      sourceCitation: BMI_SOURCE,
    };
  }

  // 2. Bình thường (18.5 - 22.9)
  if (bmi <= 22.9) {
    return {
      bmi,
      stage: 'NORMAL',
      label: 'Thể Trạng Bình Thường / Lý Tưởng (WHO Châu Á)',
      badgeText: 'Thể Trạng Chuẩn',
      severity: 'normal',
      bgClass: 'bg-emerald-50/50',
      borderClass: 'border-emerald-200',
      textClass: 'text-emerald-900',
      badgeBgClass: 'bg-emerald-100 border border-emerald-300',
      badgeTextClass: 'text-emerald-800',
      advice: 'Chỉ số thể trọng chuẩn đẹp theo người Việt Nam. Duy trì chế độ ăn và vận động đều đặn.',
      matchedRule: '18.5 ≤ BMI ≤ 22.9 kg/m²',
      sourceCitation: BMI_SOURCE,
    };
  }

  // 3. Tiền béo phì / Thừa cân (23.0 - 24.9)
  if (bmi <= 24.9) {
    return {
      bmi,
      stage: 'PRE_OBESE',
      label: 'Tiền Béo Phì / Thừa Cân (WHO Châu Á)',
      badgeText: 'Tiền Béo Phì',
      severity: 'warning',
      bgClass: 'bg-amber-50/70',
      borderClass: 'border-amber-300',
      textClass: 'text-amber-900',
      badgeBgClass: 'bg-amber-500',
      badgeTextClass: 'text-white',
      advice: 'Bắt đầu có nguy cơ tim mạch và đái tháo đường. Cần kiểm soát lượng tinh bột và tập thể dục 30p/ngày.',
      matchedRule: '23.0 ≤ BMI ≤ 24.9 kg/m²',
      sourceCitation: BMI_SOURCE,
    };
  }

  // 4. Béo phì Độ 1 (25.0 - 29.9)
  if (bmi <= 29.9) {
    return {
      bmi,
      stage: 'OBESE_1',
      label: 'Béo Phì Độ I (WHO Châu Á)',
      badgeText: 'Béo Phì Độ I',
      severity: 'orange',
      bgClass: 'bg-orange-50/80',
      borderClass: 'border-orange-300',
      textClass: 'text-orange-900',
      badgeBgClass: 'bg-orange-600',
      badgeTextClass: 'text-white',
      advice: 'Tăng nguy cơ bệnh tim mạch, mỡ máu và gan nhiễm mỡ. Khuyến cáo giảm cân chủ động 5-10% thể trọng.',
      matchedRule: '25.0 ≤ BMI ≤ 29.9 kg/m²',
      sourceCitation: BMI_SOURCE,
    };
  }

  // 5. Béo phì Độ 2 (>= 30.0)
  return {
    bmi,
    stage: 'OBESE_2',
    label: 'Béo Phì Độ II (Nguy Hiểm - WHO Châu Á)',
    badgeText: 'Béo Phì Độ II',
    severity: 'danger',
    bgClass: 'bg-rose-50/90',
    borderClass: 'border-rose-400',
    textClass: 'text-rose-900',
    badgeBgClass: 'bg-rose-600',
    badgeTextClass: 'text-white',
    advice: 'Nguy cơ cao các biến chứng mạch vành, đột quỵ và hội chứng chuyển hóa. Cần can thiệp y khoa tích cực.',
    matchedRule: 'BMI ≥ 30.0 kg/m²',
    sourceCitation: BMI_SOURCE,
  };
}

/**
 * Đánh giá chỉ số bão hòa oxy máu mao mạch SpO2
 */
export function evaluateSpO2(spO2Val: string | number | undefined): SpO2Evaluation {
  const v = Number(spO2Val);
  if (!v || isNaN(v)) {
    return {
      label: 'Chưa đo SpO2',
      badgeText: 'Chưa đo',
      severity: 'normal',
      colorClass: 'text-slate-600',
      badgeClass: 'bg-slate-100 text-slate-600',
      matchedRule: 'Chưa nhập SpO2',
      sourceCitation: SPO2_SOURCE,
    };
  }
  if (v >= 96) {
    return {
      label: 'Bão hòa Oxy Tốt (≥ 96%)',
      badgeText: 'Bình Thường',
      severity: 'normal',
      colorClass: 'text-emerald-700',
      badgeClass: 'bg-emerald-100 text-emerald-800 border border-emerald-200',
      matchedRule: 'SpO2 ≥ 96%',
      sourceCitation: SPO2_SOURCE,
    };
  }
  if (v >= 94) {
    return {
      label: 'Cần Theo Dõi (94 - 95%)',
      badgeText: 'Hơi Giảm',
      severity: 'warning',
      colorClass: 'text-amber-700',
      badgeClass: 'bg-amber-100 text-amber-800 border border-amber-200',
      matchedRule: '94% ≤ SpO2 ≤ 95%',
      sourceCitation: SPO2_SOURCE,
    };
  }
  return {
    label: 'Cảnh Báo Thiếu Oxy Mô (< 94%)',
    badgeText: 'Suy Hô Hấp Cấp',
    severity: 'danger',
    colorClass: 'text-rose-700 font-black',
    badgeClass: 'bg-rose-600 text-white animate-pulse',
    matchedRule: 'SpO2 < 94%',
    sourceCitation: SPO2_SOURCE,
  };
}

/**
 * Đánh giá tần số tim / nhịp mạch (Heart Rate)
 */
export function evaluateHeartRate(hrVal: string | number | undefined): HeartRateEvaluation {
  const v = Number(hrVal);
  if (!v || isNaN(v)) {
    return {
      label: 'Chưa đo mạch',
      badgeText: 'Chưa đo',
      severity: 'normal',
      colorClass: 'text-slate-600',
      badgeClass: 'bg-slate-100 text-slate-600',
      matchedRule: 'Chưa nhập nhịp tim',
      sourceCitation: HR_SOURCE,
    };
  }
  if (v < 60) {
    return {
      label: 'Nhịp Tim Chậm (< 60 bpm)',
      badgeText: 'Mạch Chậm',
      severity: 'bradycardia',
      colorClass: 'text-sky-700',
      badgeClass: 'bg-sky-100 text-sky-800 border border-sky-200',
      matchedRule: 'Mạch < 60 bpm',
      sourceCitation: HR_SOURCE,
    };
  }
  if (v <= 100) {
    return {
      label: 'Nhịp Tim Bình Thường (60 - 100 bpm)',
      badgeText: 'Bình Thường',
      severity: 'normal',
      colorClass: 'text-emerald-700',
      badgeClass: 'bg-emerald-100 text-emerald-800 border border-emerald-200',
      matchedRule: '60 ≤ Mạch ≤ 100 bpm',
      sourceCitation: HR_SOURCE,
    };
  }
  return {
    label: 'Nhịp Tim Nhanh (> 100 bpm)',
    badgeText: 'Mạch Nhanh',
    severity: 'tachycardia',
    colorClass: 'text-rose-700',
    badgeClass: 'bg-rose-100 text-rose-800 border border-rose-200',
    matchedRule: 'Mạch > 100 bpm',
    sourceCitation: HR_SOURCE,
  };
}

export interface News2SubScores {
  respiratoryRate: number;
  spO2: number;
  systolicBp: number;
  heartRate: number;
  temperature: number;
}

export interface News2Evaluation {
  totalScore: number;
  subScores: News2SubScores;
  subScoreReasons: Record<keyof News2SubScores, string>;
  hasSingleScore3: boolean;
  riskLevel: 'LOW' | 'MEDIUM' | 'HIGH';
  label: string;
  badgeText: string;
  badgeClass: string;
  bgClass: string;
  borderClass: string;
  textClass: string;
  recommendation: string;
  hasData: boolean;
  sourceCitation: string;
  scopeNote: string;
}

/**
 * Thang điểm Cảnh Báo Sớm Quốc Gia NEWS-2 (National Early Warning Score 2)
 * Tính điểm thời gian thực dựa trên 5 thông số sinh hiệu chính:
 * 1. Nhịp thở (Respiratory Rate)
 * 2. Độ bão hòa oxy máu mao mạch (SpO2)
 * 3. Huyết áp tâm thu (Systolic Blood Pressure)
 * 4. Tần số tim / nhịp mạch (Heart Rate)
 * 5. Thân nhiệt (Temperature)
 */
export function evaluateNews2Score(
  respiratoryRateVal: string | number | undefined,
  spO2Val: string | number | undefined,
  systolicBpVal: string | number | undefined,
  heartRateVal: string | number | undefined,
  temperatureVal: string | number | undefined
): News2Evaluation {
  const parseVal = (val: string | number | undefined): number | null => {
    if (val === undefined || val === null || val === '') return null;
    const n = typeof val === 'number' ? val : Number(String(val).trim().replace(',', '.'));
    return Number.isFinite(n) ? n : null;
  };

  const rrRaw = parseVal(respiratoryRateVal);
  const spo2Raw = parseVal(spO2Val);
  const sbpRaw = parseVal(systolicBpVal);
  const hrRaw = parseVal(heartRateVal);
  const tempRaw = parseVal(temperatureVal);

  const hasAnyMeasurement =
    rrRaw !== null || spo2Raw !== null || sbpRaw !== null || hrRaw !== null || tempRaw !== null;

  // 1. Nhịp thở: nếu chưa nhập, mặc định 16 lần/phút (0 điểm theo chuẩn sinh lý)
  let rrScore = 0;
  let rrReason = 'Mặc định 16 l/p → 0đ';
  const effectiveRr = rrRaw !== null ? rrRaw : 16;
  if (effectiveRr <= 8) {
    rrScore = 3;
    rrReason = '≤ 8 l/p → +3đ';
  } else if (effectiveRr <= 11) {
    rrScore = 1;
    rrReason = '9–11 l/p → +1đ';
  } else if (effectiveRr <= 20) {
    rrScore = 0;
    rrReason = rrRaw !== null ? '12–20 l/p → 0đ' : 'Mặc định 16 l/p → 0đ';
  } else if (effectiveRr <= 24) {
    rrScore = 2;
    rrReason = '21–24 l/p → +2đ';
  } else {
    rrScore = 3;
    rrReason = '≥ 25 l/p → +3đ';
  }

  // 2. SpO2 (%) — Scale 1 (người không suy hô hấp tăng CO2 mạn)
  let spo2Score = 0;
  let spo2Reason = 'Chưa đo → 0đ';
  if (spo2Raw !== null) {
    if (spo2Raw <= 91) {
      spo2Score = 3;
      spo2Reason = '≤ 91% → +3đ';
    } else if (spo2Raw <= 93) {
      spo2Score = 2;
      spo2Reason = '92–93% → +2đ';
    } else if (spo2Raw <= 95) {
      spo2Score = 1;
      spo2Reason = '94–95% → +1đ';
    } else {
      spo2Score = 0;
      spo2Reason = '≥ 96% → 0đ';
    }
  }

  // 3. Huyết áp tâm thu (mmHg)
  let sbpScore = 0;
  let sbpReason = 'Chưa đo → 0đ';
  if (sbpRaw !== null) {
    if (sbpRaw <= 90) {
      sbpScore = 3;
      sbpReason = '≤ 90 mmHg → +3đ';
    } else if (sbpRaw <= 100) {
      sbpScore = 2;
      sbpReason = '91–100 mmHg → +2đ';
    } else if (sbpRaw <= 110) {
      sbpScore = 1;
      sbpReason = '101–110 mmHg → +1đ';
    } else if (sbpRaw <= 219) {
      sbpScore = 0;
      sbpReason = '111–219 mmHg → 0đ';
    } else {
      sbpScore = 3;
      sbpReason = '≥ 220 mmHg → +3đ';
    }
  }

  // 4. Mạch / Tần số tim (bpm)
  let hrScore = 0;
  let hrReason = 'Chưa đo → 0đ';
  if (hrRaw !== null) {
    if (hrRaw <= 40) {
      hrScore = 3;
      hrReason = '≤ 40 bpm → +3đ';
    } else if (hrRaw <= 50) {
      hrScore = 1;
      hrReason = '41–50 bpm → +1đ';
    } else if (hrRaw <= 90) {
      hrScore = 0;
      hrReason = '51–90 bpm → 0đ';
    } else if (hrRaw <= 110) {
      hrScore = 1;
      hrReason = '91–110 bpm → +1đ';
    } else if (hrRaw <= 130) {
      hrScore = 2;
      hrReason = '111–130 bpm → +2đ';
    } else {
      hrScore = 3;
      hrReason = '≥ 131 bpm → +3đ';
    }
  }

  // 5. Thân nhiệt (°C)
  let tempScore = 0;
  let tempReason = 'Chưa đo → 0đ';
  if (tempRaw !== null) {
    if (tempRaw <= 35.0) {
      tempScore = 3;
      tempReason = '≤ 35.0°C → +3đ';
    } else if (tempRaw <= 36.0) {
      tempScore = 1;
      tempReason = '35.1–36.0°C → +1đ';
    } else if (tempRaw <= 38.0) {
      tempScore = 0;
      tempReason = '36.1–38.0°C → 0đ';
    } else if (tempRaw <= 39.0) {
      tempScore = 1;
      tempReason = '38.1–39.0°C → +1đ';
    } else {
      tempScore = 2;
      tempReason = '≥ 39.1°C → +2đ';
    }
  }

  const subScores: News2SubScores = {
    respiratoryRate: rrScore,
    spO2: spo2Score,
    systolicBp: sbpScore,
    heartRate: hrScore,
    temperature: tempScore
  };

  const subScoreReasons: Record<keyof News2SubScores, string> = {
    respiratoryRate: rrReason,
    spO2: spo2Reason,
    systolicBp: sbpReason,
    heartRate: hrReason,
    temperature: tempReason
  };

  const totalScore = rrScore + spo2Score + sbpScore + hrScore + tempScore;
  const hasSingleScore3 =
    rrScore === 3 || spo2Score === 3 || sbpScore === 3 || hrScore === 3 || tempScore === 3;

  // Phân tầng nguy cơ theo chuẩn NEWS-2:
  // - 0 - 4: Low Risk (Green) "Nguy cơ thấp - Ổn định lâm sàng"
  // - 5 - 6 (hoặc có điểm đơn lẻ 3): Medium Risk (Amber) "Nguy cơ trung bình - Cần theo dõi sát"
  // - >= 7: High Risk (Red) "Nguy cơ cao - Cảnh báo suy sụp lâm sàng cấp tính"
  let riskLevel: 'LOW' | 'MEDIUM' | 'HIGH';
  let label: string;
  let badgeText: string;
  let badgeClass: string;
  let bgClass: string;
  let borderClass: string;
  let textClass: string;
  let recommendation: string;

  if (totalScore >= 7) {
    riskLevel = 'HIGH';
    label = 'Nguy cơ cao - Cảnh báo suy sụp lâm sàng cấp tính';
    badgeText = `NEWS-2: ${totalScore} điểm (Nguy cơ cao)`;
    badgeClass = 'bg-rose-600 text-white animate-pulse shadow-sm';
    bgClass = 'bg-rose-50/90';
    borderClass = 'border-rose-400';
    textClass = 'text-rose-950';
    recommendation = 'Khẩn cấp: Nguy cơ suy sụp lâm sàng cấp tính đe dọa tính mạng. Bác sĩ cần đánh giá cấp cứu ngay lập tức và theo dõi liên tục.';
  } else if (totalScore >= 5 || hasSingleScore3) {
    riskLevel = 'MEDIUM';
    label = 'Nguy cơ trung bình - Cần theo dõi sát';
    badgeText = hasSingleScore3 && totalScore < 5
      ? `NEWS-2: ${totalScore} điểm (Nguy cơ trung bình - Điểm đơn lẻ 3)`
      : `NEWS-2: ${totalScore} điểm (Nguy cơ trung bình)`;
    badgeClass = 'bg-amber-500 text-white shadow-sm';
    bgClass = 'bg-amber-50/90';
    borderClass = 'border-amber-400';
    textClass = 'text-amber-950';
    recommendation = hasSingleScore3 && totalScore < 5
      ? 'Cảnh báo: Có ít nhất một chỉ số sinh hiệu ở mức báo động đỏ (3 điểm). Cần theo dõi sát và cân nhắc can thiệp y tế khẩn.'
      : 'Bệnh nhân có nguy cơ diễn tiến bất lợi. Cần theo dõi sát các dấu hiệu sinh tồn và đánh giá lại đáp ứng lâm sàng thường xuyên.';
  } else {
    riskLevel = 'LOW';
    label = 'Nguy cơ thấp - Ổn định lâm sàng';
    badgeText = `NEWS-2: ${totalScore} điểm (Nguy cơ thấp)`;
    badgeClass = 'bg-emerald-600 text-white shadow-sm';
    bgClass = 'bg-emerald-50/70';
    borderClass = 'border-emerald-300';
    textClass = 'text-emerald-950';
    recommendation = 'Dấu hiệu sinh tồn trong giới hạn an toàn, ổn định lâm sàng. Tiếp tục theo dõi và điều trị theo phác đồ thường quy.';
  }

  return {
    totalScore,
    subScores,
    subScoreReasons,
    hasSingleScore3,
    riskLevel,
    label,
    badgeText,
    badgeClass,
    bgClass,
    borderClass,
    textClass,
    recommendation,
    hasData: hasAnyMeasurement,
    sourceCitation: NEWS2_SOURCE,
    scopeNote: NEWS2_SCOPE_NOTE
  };
}

/**
 * Tạo câu nhận xét lâm sàng tự động chuẩn y khoa để nạp vào Lời dặn dò / Kế hoạch điều trị
 */
export function generateClinicalVitalsNote(
  systolic: string | number,
  diastolic: string | number,
  weight: string | number,
  height: string | number,
  respiratoryRate?: string | number,
  spO2?: string | number,
  heartRate?: string | number,
  temperature?: string | number
): string {
  const bp = evaluateBloodPressure(systolic, diastolic);
  const bmi = evaluateBmiAsia(weight, height);
  const news2 = evaluateNews2Score(respiratoryRate, spO2, systolic, heartRate, temperature);

  const parts: string[] = [];
  if (bp.stage !== 'UNKNOWN') {
    parts.push(`Huyết áp ${systolic}/${diastolic} mmHg (${bp.label}).`);
  }
  if (bmi.stage !== 'UNKNOWN') {
    parts.push(`Thể trạng: BMI ${bmi.bmi} kg/m² (${bmi.badgeText} theo chuẩn WHO Châu Á).`);
  }
  if (news2.hasData) {
    parts.push(`Thang điểm cảnh báo sớm NEWS-2: ${news2.totalScore} điểm (${news2.label}).`);
  }

  const adviceParts: string[] = [];
  if (bp.advice) adviceParts.push(bp.advice);
  if (bmi.advice) adviceParts.push(bmi.advice);
  if (news2.hasData && news2.recommendation) adviceParts.push(news2.recommendation);

  if (parts.length === 0) return '';

  return `[ĐÁNH GIÁ THỂ TRẠNG & SINH HIỆU]: ${parts.join(' ')}\n[KHUYẾN CÁO LỐI SỐNG & LÂM SÀNG]: ${adviceParts.join(' ')}`;
}

export interface News2MatrixRow {
  key: keyof News2SubScores;
  label: string;
  unit: string;
  cells: [string, string, string, string, string, string, string]; // 3 | 2 | 1 | 0 | 1 | 2 | 3
}

export const CLINICAL_GUIDELINES = {
  news2: {
    title: 'Thang Điểm Cảnh Báo Sớm Quốc Gia NEWS-2 (National Early Warning Score 2)',
    organization: 'Royal College of Physicians (RCP London, UK) & NHS England',
    documentName: 'National Early Warning Score (NEWS) 2: Standardising the assessment of acute-illness severity in the NHS (12/2017)',
    url: 'https://www.rcp.ac.uk/improving-care/resources/national-early-warning-score-news-2/',
    scopeNote: NEWS2_SCOPE_NOTE,
    scoreColumns: [3, 2, 1, 0, 1, 2, 3] as const,
    matrix: [
      {
        key: 'respiratoryRate',
        label: 'Nhịp thở',
        unit: 'lần/phút',
        cells: ['≤ 8', '—', '9 – 11', '12 – 20', '—', '21 – 24', '≥ 25'],
      },
      {
        key: 'spO2',
        label: 'SpO2 (Scale 1)',
        unit: '%',
        cells: ['≤ 91', '92 – 93', '94 – 95', '≥ 96', '—', '—', '—'],
      },
      {
        key: 'systolicBp',
        label: 'HA tâm thu',
        unit: 'mmHg',
        cells: ['≤ 90', '91 – 100', '101 – 110', '111 – 219', '—', '—', '≥ 220'],
      },
      {
        key: 'heartRate',
        label: 'Mạch / Nhịp tim',
        unit: 'lần/phút',
        cells: ['≤ 40', '—', '41 – 50', '51 – 90', '91 – 110', '111 – 130', '≥ 131'],
      },
      {
        key: 'temperature',
        label: 'Thân nhiệt',
        unit: '°C',
        cells: ['≤ 35.0', '—', '35.1 – 36.0', '36.1 – 38.0', '38.1 – 39.0', '≥ 39.1', '—'],
      },
    ] as News2MatrixRow[],
    riskTiers: [
      {
        riskLevel: 'LOW' as const,
        range: 'Tổng 0 – 4 điểm (không có chỉ số nào = 3đ)',
        label: 'Nguy cơ thấp - Ổn định lâm sàng',
        action: 'Theo dõi thường quy tối thiểu mỗi 4–6 giờ (nội trú) hoặc khám ngoại trú theo phác đồ.',
      },
      {
        riskLevel: 'MEDIUM_SINGLE' as const,
        range: 'Điểm đơn lẻ = 3 ở bất kỳ 1 chỉ số nào (dù tổng < 5)',
        label: 'Nguy cơ thấp-trung bình (Red score)',
        action: 'Bác sĩ trực tiếp đánh giá khẩn cấp, tìm nguyên nhân và tăng tần suất theo dõi sinh hiệu.',
      },
      {
        riskLevel: 'MEDIUM' as const,
        range: 'Tổng 5 – 6 điểm',
        label: 'Nguy cơ trung bình - Cần theo dõi sát',
        action: 'Bác sĩ khám đánh giá khẩn trương trong ≤ 30 phút, theo dõi sát tối thiểu mỗi 1 giờ.',
      },
      {
        riskLevel: 'HIGH' as const,
        range: 'Tổng ≥ 7 điểm',
        label: 'Nguy cơ cao - Cảnh báo suy sụp lâm sàng cấp tính',
        action: 'Cấp cứu khẩn: kích hoạt đội phản ứng nhanh / hồi sức, theo dõi sinh hiệu liên tục.',
      },
    ],
  },
  bp: {
    title: 'Phân Độ Tăng Huyết Áp Người Trưởng Thành',
    organization: 'Hội Tim Mạch Học Quốc Gia Việt Nam (VNHA / VSH 2022) & ESC/ESH (2018–2023)',
    documentName: 'Khuyến cáo Chẩn đoán và Điều trị Tăng Huyết Áp — Hội Tim Mạch Học Quốc Gia Việt Nam (VNHA 2022) & ESC/ESH Guidelines',
    url: 'https://vnha.org.vn',
    ruleNote: 'Quy tắc phân độ: Đo ở tư thế ngồi nghỉ 5 phút. Khi SBP và DBP rơi vào hai mức độ khác nhau, chọn mức phân độ CAO HƠN (trừ THA tâm thu đơn độc: SBP ≥ 140 và DBP < 90 mmHg).',
    rows: [
      { stage: 'OPTIMAL' as const, label: 'Huyết áp tối ưu', sbp: '< 120', logic: 'và', dbp: '< 80' },
      { stage: 'NORMAL' as const, label: 'Huyết áp bình thường', sbp: '120 – 129', logic: 'và/hoặc', dbp: '80 – 84' },
      { stage: 'HIGH_NORMAL' as const, label: 'Bình thường cao (Tiền THA)', sbp: '130 – 139', logic: 'và/hoặc', dbp: '85 – 89' },
      { stage: 'GRADE_1' as const, label: 'Tăng huyết áp Độ 1', sbp: '140 – 159', logic: 'và/hoặc', dbp: '90 – 99' },
      { stage: 'GRADE_2' as const, label: 'Tăng huyết áp Độ 2', sbp: '160 – 179', logic: 'và/hoặc', dbp: '100 – 109' },
      { stage: 'CRISIS' as const, label: 'Cơn THA Khẩn Cấp / Độ 3', sbp: '≥ 180', logic: 'và/hoặc', dbp: '≥ 110' },
      { stage: 'ISOLATED_SYSTOLIC' as const, label: 'THA tâm thu đơn độc', sbp: '≥ 140', logic: 'và', dbp: '< 90' },
    ],
  },
  bmi: {
    title: 'Phân Loại Thể Trạng BMI Cho Người Trưởng Thành Châu Á / Việt Nam',
    organization: 'WHO Khu Vực Tây Thái Bình Dương (WPRO / IDI 2000) & Bộ Y Tế Việt Nam',
    documentName: 'The Asia-Pacific Perspective: Redefining Obesity and its Treatment (WHO WPRO/IASO/IOTF 2000) & Quyết định 2892/QĐ-BYT (2022)',
    url: 'https://iris.who.int/handle/10665/206936',
    formula: 'BMI = Cân nặng (kg) / [Chiều cao (m)]²',
    rationale: 'Người Châu Á có tỷ lệ mỡ cơ thể và nguy cơ chuyển hóa/tim mạch cao hơn ở cùng mức BMI so với người Âu-Mỹ, nên ngưỡng Thừa cân bắt đầu từ 23.0 kg/m² và Béo phì từ 25.0 kg/m² (thay vì 25 và 30).',
    rows: [
      { stage: 'UNDERWEIGHT' as const, label: 'Thiếu cân (Gầy)', range: '< 18.5 kg/m²', risk: 'Nguy cơ suy dinh dưỡng, giảm miễn dịch' },
      { stage: 'NORMAL' as const, label: 'Bình thường (Lý tưởng)', range: '18.5 – 22.9 kg/m²', risk: 'Nguy cơ trung bình thấp' },
      { stage: 'PRE_OBESE' as const, label: 'Thừa cân (Tiền béo phì)', range: '23.0 – 24.9 kg/m²', risk: 'Tăng nguy cơ tim mạch & đái tháo đường' },
      { stage: 'OBESE_1' as const, label: 'Béo phì Độ I', range: '25.0 – 29.9 kg/m²', risk: 'Nguy cơ trung bình – cao' },
      { stage: 'OBESE_2' as const, label: 'Béo phì Độ II', range: '≥ 30.0 kg/m²', risk: 'Nguy cơ rất cao (bệnh chuyển hóa & mạch vành)' },
    ],
  },
  aux: {
    spo2: {
      title: 'Ngưỡng Bão Hòa Oxy Máu Mao Mạch (SpO2)',
      organization: 'British Thoracic Society (BTS 2017) & RCP NEWS2 Scale 1',
      documentName: 'BTS Guideline for Oxygen Use in Adults in Healthcare and Emergency Settings (Thorax 2017)',
      url: 'https://www.brit-thoracic.org.uk/quality-improvement/guidelines/emergency-oxygen/',
      rows: [
        { severity: 'normal' as const, label: 'Bình thường (Bão hòa Oxy tốt)', range: '≥ 96%', note: 'Đạt mục tiêu oxy hóa máu sinh lý (Scale 1)' },
        { severity: 'warning' as const, label: 'Hơi giảm (Cần theo dõi)', range: '94% – 95%', note: 'Theo dõi hô hấp, đối chiếu bệnh nền hô hấp' },
        { severity: 'danger' as const, label: 'Thiếu Oxy Mô / Suy Hô Hấp Cấp', range: '< 94%', note: 'Báo động giảm oxy máu (trừ bệnh nhân COPD mục tiêu 88–92%)' },
      ],
    },
    hr: {
      title: 'Ngưỡng Tần Số Tim / Nhịp Mạch Lúc Nghỉ (Người Lớn)',
      organization: 'American Heart Association (AHA) & European Society of Cardiology (ESC)',
      documentName: 'AHA All About Heart Rate (Pulse) & ESC Clinical Practice Guidelines',
      url: 'https://www.heart.org/en/health-topics/high-blood-pressure/the-facts-about-high-blood-pressure/all-about-heart-rate-pulse',
      rows: [
        { severity: 'bradycardia' as const, label: 'Nhịp tim chậm (Bradycardia)', range: '< 60 bpm', note: 'Có thể sinh lý ở VĐV hoặc block nhĩ-thất / suy nút xoang' },
        { severity: 'normal' as const, label: 'Nhịp tim bình thường', range: '60 – 100 bpm', note: 'Giới hạn sinh lý người trưởng thành lúc nghỉ' },
        { severity: 'tachycardia' as const, label: 'Nhịp tim nhanh (Tachycardia)', range: '> 100 bpm', note: 'Cần tầm soát sốt, mất nước, cường giáp, thiếu máu, rối loạn nhịp' },
      ],
    },
  },
} as const;
