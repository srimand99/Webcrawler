package webcrawler;

public class App {
    public static void main(String[] args) {
        String seedUrl = "https://www.uhcl.edu/"; 
        int maxDepth = 1;
        int numThreads = 4;
        

        
        ConcurrentCrawler crawler = new ConcurrentCrawler(numThreads,maxDepth);
        try {
			crawler.start(seedUrl);
		} catch (InterruptedException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
    }
}
