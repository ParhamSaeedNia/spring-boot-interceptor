package ir.sematec.interceptor.config;



import io.github.bucket4j.Bucket;
import io.github.bucket4j.ConsumptionProbe;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.springframework.http.HttpStatus;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.ModelAndView;

import java.util.concurrent.TimeUnit;

public class RateLimitInterceptor implements HandlerInterceptor {

	Logger log = org.slf4j.LoggerFactory.getLogger(this.getClass());

	private final Bucket bucket;
	private final int numTokens;

	public RateLimitInterceptor ( Bucket bucket, int numTokens) {
		this.bucket = bucket;
		this.numTokens = numTokens;
	}

	@Override
	public void afterCompletion(HttpServletRequest request,
								HttpServletResponse response, Object object, Exception arg3)
			throws Exception {
		log.info("Request is complete");
	}

	@Override
	public void postHandle(HttpServletRequest request,
			HttpServletResponse response, Object object, ModelAndView model)
			throws Exception {
		log.info("Handler execution is complete");
	}

	@Override
	public boolean preHandle(HttpServletRequest request,
			HttpServletResponse response, Object object) throws Exception {
		ConsumptionProbe probe = this.bucket.tryConsumeAndReturnRemaining(this.numTokens);
		if (probe.isConsumed()) {
			response.addHeader("X-Rate-Limit-Remaining",
					Long.toString(probe.getRemainingTokens()));
			return true;
		}
		response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value()); // 429
		response.addHeader("X-Rate-Limit-Retry-After-Milliseconds",
				Long.toString(TimeUnit.NANOSECONDS.toMillis(probe.getNanosToWaitForRefill())));
		return false;
	}

}