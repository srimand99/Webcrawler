package webcrawler;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringReader;
import java.util.Set;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.ReentrantLock;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.select.Elements;

public class CrawlerTask implements Runnable {
    private final BlockingQueue<UrlDepth> queue;
    private final Set<String> visited;
    private final int maxDepth;
    private final AtomicInteger inFlight;
    private final UrlDepth poisonPill;
    private static final ReentrantLock fileLock = new ReentrantLock();

    public CrawlerTask(BlockingQueue<UrlDepth> queue, Set<String> visited,
                       int maxDepth, AtomicInteger inFlight, UrlDepth poisonPill) {
        this.queue = queue;
        this.visited = visited;
        this.maxDepth = maxDepth;
        this.inFlight = inFlight;
        this.poisonPill = poisonPill;
    }

    @Override
    public void run() {
        try {
            while (true) {
                UrlDepth item = queue.take(); 
                if (item == poisonPill) {
                    break; // graceful exit
                }

                inFlight.incrementAndGet();
                try {
                    processUrl(item);
                } catch (Exception e) {
                    System.err.println("Error processing: " + item.url + " -> " + e.getMessage());
                } finally {
                    inFlight.decrementAndGet();
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt(); 
        }
    }
    private void writeToFile(String line) {
        fileLock.lock(); // acquire lock
        try (PrintWriter out = new PrintWriter(new BufferedWriter(new FileWriter("parsed_links.txt", true)))) {
            out.println(line);
        } catch (IOException e) {
            System.err.println("Error writing to file: " + e.getMessage());
        } finally {
            fileLock.unlock(); // release lock
        }
    }

    private void processUrl(UrlDepth item) throws Exception {
        System.out.println("Thread " + Thread.currentThread().getName() + " processing "
                            + item.url + " (depth " + item.depth + ")");

        Document doc = Jsoup.connect(item.url).get();
        Elements links = doc.select("a[href]");
        String html = doc.html();
        String firstParagraph = "";
        if (doc.select("p").first() != null) {
            firstParagraph = doc.select("p").first().text();
        }

        //BufferedReader reader = new BufferedReader(new StringReader(firstParagraph));
        //String firstLine = reader.readLine();
        writeToFile(item.url + " -> " + firstParagraph);

        if (item.depth < maxDepth) {
            for (var link : links) {
                String newUrl = link.attr("abs:href");
                if (visited.add(newUrl)) { // only add if not visited
                    queue.put(new UrlDepth(newUrl, item.depth + 1));
                }
            }
        }
    }
}
