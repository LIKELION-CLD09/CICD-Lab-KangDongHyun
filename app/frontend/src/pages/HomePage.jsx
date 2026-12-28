import React from "react";

export default function HomePage({ admin, nav }) {
  return (
    <>
      <p>
        {admin
          ? "신청 내역을 검토하고 자원의 운영 상태를 관리하세요."
          : "필요한 공간과 장비를 찾고 내 예약의 진행 상황을 확인하세요."}
      </p>
      <div className="grid">
        <section className="hero">
          <small>{admin ? "예약 운영" : "회의실 · 공용 장비"}</small>
          <h2>{admin ? "전체 예약 검토" : "어떤 자원이 필요하세요?"}</h2>
          {nav(
            admin ? "전체 예약 보기 →" : "자원 찾기 →",
            admin ? "queue" : "resources",
          )}
        </section>
        <section>
          <h2>{admin ? "자원 관리" : "내 예약"}</h2>
          <p>
            {admin
              ? "등록 정보와 운영 상태를 변경합니다."
              : "신청 결과와 이용 일정을 확인합니다."}
          </p>
          {nav(
            admin ? "자원 관리 열기" : "내 예약 보기",
            admin ? "manage" : "mine",
          )}
        </section>
      </div>
      <h2>최근 내 예약</h2>
    </>
  );
}
