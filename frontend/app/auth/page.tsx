"use client";

import React, { useEffect } from "react";
import { useRouter } from "next/navigation";
import { AuthExperience } from "@/components/AuthExperience";
import { useHealmo } from "@/components/HealmoProvider";

export default function AuthPage() {
  const router = useRouter();
  const { authStatus, needsSurvey, resurveyOpen } = useHealmo();

  useEffect(() => {
    if (authStatus === "authenticated" && !needsSurvey && !resurveyOpen) {
      router.replace("/");
    }
  }, [authStatus, needsSurvey, resurveyOpen, router]);

  return <AuthExperience forceSurveyMode={needsSurvey || resurveyOpen} />;
}
