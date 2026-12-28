const messages = {
  INVALID_CREDENTIALS: "이메일과 비밀번호를 다시 확인해 주세요.",
  UNAUTHENTICATED: "로그인 시간이 만료되었습니다. 다시 로그인해 주세요.",
  CSRF_INVALID:
    "화면의 인증 정보가 만료되었습니다. 새로고침 후 다시 시도해 주세요.",
  FORBIDDEN: "이 작업을 수행할 권한이 없습니다.",
  RESERVATION_OVERLAP:
    "선택한 시간에 이미 예약이 있습니다. 다른 시간대를 선택해 주세요.",
  INVALID_RESERVATION_TIME:
    "현재 이후의 시간으로, 시작부터 종료까지 8시간 이내로 선택해 주세요.",
  RESOURCE_UNAVAILABLE:
    "현재 예약할 수 없는 자원입니다. 다른 자원을 선택해 주세요.",
  EMAIL_DUPLICATED:
    "이미 가입한 이메일입니다. 로그인하거나 다른 이메일을 입력해 주세요.",
  CONCURRENT_MODIFICATION:
    "다른 사용자가 먼저 변경했습니다. 상세 화면을 다시 열어 주세요.",
  INVALID_STATUS_TRANSITION:
    "예약 상태가 바뀌었습니다. 상세 화면을 다시 확인해 주세요.",
};
export async function api(path, method = "GET", body) {
  const headers = {};
  if (method !== "GET") {
    const csrf = await api("/auth/csrf");
    headers[csrf.headerName] = csrf.token;
    if (body) headers["Content-Type"] = "application/json";
  }
  let res;
  try {
    res = await fetch("/api" + path, {
      method,
      headers,
      credentials: "same-origin",
      body: body && JSON.stringify(body),
    });
  } catch {
    throw new Error(
      "서버에 연결할 수 없습니다. 연결 상태를 확인한 뒤 다시 시도해 주세요.",
    );
  }
  if (res.status === 204) return null;
  const data = await res.json().catch(() => ({}));
  if (!res.ok) {
    if (res.status === 401 && path !== "/auth/login")
      window.dispatchEvent(new Event("session-ended"));
    throw new Error(
      messages[data.code] ||
        (res.status < 500 && /[가-힣]/.test(data.message)
          ? data.message
          : "요청을 처리하지 못했습니다. 잠시 후 다시 시도해 주세요."),
    );
  }
  return data;
}
