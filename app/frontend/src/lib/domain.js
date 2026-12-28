export const labels = {
  AVAILABLE: "사용 가능",
  MAINTENANCE: "점검 중",
  UNAVAILABLE: "사용 불가",
  PENDING: "승인 대기",
  APPROVED: "승인",
  CANCELED: "취소",
  REJECTED: "반려",
  COMPLETED: "완료",
  NO_SHOW: "노쇼",
  MEETING_ROOM: "회의실",
  EQUIPMENT: "장비",
};
export const states = ["AVAILABLE", "MAINTENANCE", "UNAVAILABLE"],
  types = ["MEETING_ROOM", "EQUIPMENT"];
export const time = (v) =>
  new Date(v).toLocaleString("ko-KR", {
    timeZone: "Asia/Seoul",
    dateStyle: "short",
    timeStyle: "short",
  });
export const kstMinute = (ms) =>
  new Date(ms + 9 * 3600000).toISOString().slice(0, 16);
