package com.cybersafety.guardian.core;

import org.junit.Test;
import static org.junit.Assert.*;

public class RiskEngineTest {
    @Test public void suspiciousVerificationLinkIsHighRisk(){RiskEngine.Result r=RiskEngine.scanUrl("http://192.168.1.1/urgent-kyc-login");assertTrue(r.score>=70);}
    @Test public void normalHttpsLinkIsLowerRisk(){RiskEngine.Result r=RiskEngine.scanUrl("https://example.org/help");assertTrue(r.score<70);}
    @Test public void directThreatEscalates(){RiskEngine.Result r=RiskEngine.harassment("I will find you and hurt you");assertTrue(r.score>=50);}
}
