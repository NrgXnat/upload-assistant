package org.nrg.xnat.upload.ui;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.*;

/**
 * An override of the standard thread pool executor class to allow for capturing messaging from exceptions that occur
 * inside of the thread pool.
 */
public class LoggingThreadPoolExecutor extends ThreadPoolExecutor {
    public LoggingThreadPoolExecutor() {
        this(0, Integer.MAX_VALUE, 60L, TimeUnit.SECONDS, new SynchronousQueue<Runnable>());
    }

    public LoggingThreadPoolExecutor(final int corePoolSize, final int maximumPoolSize, final long keepAliveTime, final TimeUnit unit, final BlockingQueue<Runnable> workQueue) {
        this(corePoolSize, maximumPoolSize, keepAliveTime, unit, workQueue, Executors.defaultThreadFactory(), DEFAULT_HANDLER);
    }

    @SuppressWarnings("unused")
    public LoggingThreadPoolExecutor(final int corePoolSize, final int maximumPoolSize, final long keepAliveTime, final TimeUnit unit, final BlockingQueue<Runnable> workQueue, final ThreadFactory threadFactory) {
        this(corePoolSize, maximumPoolSize, keepAliveTime, unit, workQueue, threadFactory, DEFAULT_HANDLER);
    }

    @SuppressWarnings("unused")
    public LoggingThreadPoolExecutor(final int corePoolSize, final int maximumPoolSize, final long keepAliveTime, final TimeUnit unit, final BlockingQueue<Runnable> workQueue, final RejectedExecutionHandler handler) {
        this(corePoolSize, maximumPoolSize, keepAliveTime, unit, workQueue, Executors.defaultThreadFactory(), handler);
    }

    public LoggingThreadPoolExecutor(final int corePoolSize, final int maximumPoolSize, final long keepAliveTime, final TimeUnit unit, final BlockingQueue<Runnable> workQueue, final ThreadFactory threadFactory, final RejectedExecutionHandler handler) {
        super(corePoolSize, maximumPoolSize, keepAliveTime, unit, workQueue, threadFactory, handler);
    }

    public static void setUseLoggingExecutor(final boolean useLoggingExecutor) {
        _useLoggingExecutor = useLoggingExecutor;
    }

    public static ExecutorService newCachedThreadPool() {
        return _useLoggingExecutor ? new LoggingThreadPoolExecutor()
                                   : Executors.newCachedThreadPool();
    }

    public static ExecutorService newFixedThreadPool(int nThreads) {
        return _useLoggingExecutor ? new LoggingThreadPoolExecutor(nThreads, nThreads, 0L, TimeUnit.MILLISECONDS, new LinkedBlockingQueue<Runnable>())
                                   : Executors.newFixedThreadPool(nThreads);
    }

    public static ExecutorService newSingleThreadExecutor() {
        return _useLoggingExecutor ? new LoggingThreadPoolExecutor(1, 1, 0L, TimeUnit.MILLISECONDS, new LinkedBlockingQueue<Runnable>())
                                   : Executors.newSingleThreadExecutor();
    }

    /**
     * This is the money right here. We can capture both the runnable object and any throwables that result from
     * execution.
     *
     * @param runnable  The runnable object that has completed execution.
     * @param throwable The throwable error, if any.
     */
    @Override
    protected void afterExecute(final Runnable runnable, final Throwable throwable) {
        super.afterExecute(runnable, throwable);
        final String runnableClassName = runnable.getClass().getName();
        if (throwable == null) {
            try {
                if (runnable instanceof Future<?>) {
                    final Object result = ((Future<?>) runnable).get();
                    if (result == null) {
                        _log.debug("I seemed to get a normal result from a runnable object of type {}, but that result was null.", runnableClassName);
                    } else {
                        _log.debug("I got a normal result from a runnable object of type {}: {}", runnableClassName, result.toString());
                    }
                } else {
                    _log.debug("A runnable of type {} completed normally.", runnableClassName);
                }
            } catch (final CancellationException e) {
                _log.warn("A runnable task of type " + runnableClassName + " was cancelled", e);
            } catch (final ExecutionException e) {
                _log.warn("A runnable task of type " + runnableClassName + " had some kind of exception", e);
            } catch (final InterruptedException e) {
                _log.warn("A runnable task of type " + runnableClassName + " was interrupted.", e);
                Thread.currentThread().interrupt();
            }
        } else {
            _log.warn("A runnable task of type " + runnableClassName + " threw an exception of type: " + throwable.getClass().getName(), throwable);
        }
    }

    private static final Logger                   _log            = LoggerFactory.getLogger(LoggingThreadPoolExecutor.class);
    private static final RejectedExecutionHandler DEFAULT_HANDLER = new AbortPolicy();

    private static boolean _useLoggingExecutor = false;
}
