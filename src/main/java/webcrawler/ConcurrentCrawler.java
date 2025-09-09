package webcrawler;

import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.*;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.select.Elements;

public class ConcurrentCrawler {

    final ExecutorService executor;
    final BlockingQueue<UrlDepth> queue;
    final Set<String> visited;
    final int maxDepth;
    final int numThreads;
    final AtomicInteger inFlight = new AtomicInteger(0);

    
    static final UrlDepth POISON_PILL = new UrlDepth("STOP", -1);

    public ConcurrentCrawler(int numThreads, int maxDepth) {
        this.executor = Executors.newFixedThreadPool(numThreads);
        this.queue = new LinkedBlockingQueue<>();
        this.visited = ConcurrentHashMap.newKeySet();
        this.maxDepth = maxDepth;
        this.numThreads = numThreads;
    }

    public void start(String seedUrl) throws InterruptedException {
        queue.add(new UrlDepth(seedUrl, 0));
        visited.add(seedUrl);

      
        for (int i = 0; i < numThreads; i++) {
            executor.submit(new CrawlerTask(queue, visited, maxDepth, inFlight, POISON_PILL));
        }

       
        monitorAndShutdown();
        System.out.println("All worker threads have finished. Exiting program.");
    }

    private void monitorAndShutdown() throws InterruptedException {
        while (true) {
            Thread.sleep(1000); 
            if (queue.isEmpty() && inFlight.get() == 0) {
                System.out.println("Inserting poison pills...");
                // Insert poison pills to stop workers
                for (int i = 0; i < numThreads; i++) {
                    queue.put(POISON_PILL);
                }
                executor.shutdown();
                break;
            }
        }
    }
}
